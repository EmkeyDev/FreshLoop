package com.freshloop.service.forecast;

import com.freshloop.model.DailySale;
import com.freshloop.model.Product;
import com.freshloop.model.Weather;
import com.freshloop.repository.DailySaleRepository;
import com.freshloop.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.freshloop.service.settings.Region.Country;
import com.freshloop.service.settings.SettingsService;
import com.freshloop.service.weather.WeatherService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Прогноз спроса на день: гребневая (ridge) линейная регрессия по каждому товару.
 * Признаки: день недели, погода, праздник, температура. Если истории мало (меньше 14 дней),
 * берём среднее по тому же дню недели.
 *
 * Ограничение: модель учится на «продано», а в дни, когда всё раскупили, настоящий спрос был больше.
 * Позже стоит учитывать такие дни отдельно (например, по времени последней продажи из кассы).
 */
@Service
public class ForecastService {

    /** Себестоимость как доля цены: столько теряет кафе на каждой выброшенной штуке. */
    public static final double COST_SHARE = 0.45;
    private static final double LAMBDA = 0.8;
    private static final int MIN_DAYS = 14;

    public record Item(long productId, String product, double expectedDemand, int recommended,
                       Integer usualBake, int avoidedLeftover, long savingPerDay, double meanAbsError,
                       int trainingDays, String method) {
    }

    /** weatherSource: auto — погода подставлена из прогноза погоды, manual — задана вручную, null — неизвестна. */
    public record Forecast(LocalDate date, Weather weather, Integer temperature, boolean holiday,
                           double buffer, List<Item> items, long totalSavingPerDay, String weatherSource) {
    }

    private final ProductRepository products;
    private final DailySaleRepository sales;
    private final SettingsService settings;
    private final WeatherService weatherService;

    public ForecastService(ProductRepository products, DailySaleRepository sales, SettingsService settings, WeatherService weatherService) {
        this.products = products;
        this.sales = sales;
        this.settings = settings;
        this.weatherService = weatherService;
    }

    /**
     * @param buffer запас сверх прогноза в стандартных отклонениях ошибки: 0 — минимум отходов, 0.6 — баланс, 1.2 — чтобы точно хватило
     */
    @Transactional(readOnly = true)
    public Forecast forecast(LocalDate date, Weather weather, Integer temperature, Boolean holidayOverride, double buffer) {
        String source = weather != null || temperature != null ? "manual" : null;
        if (source == null) {
            var auto = weatherService.forDate(date);
            if (auto.isPresent()) {
                weather = auto.get().weather();
                temperature = auto.get().temperature();
                source = "auto";
            }
        }
        Country country = settings.current().country();
        boolean holiday = holidayOverride != null ? holidayOverride : country.isHoliday(date);
        List<Item> items = new ArrayList<>();
        long total = 0;
        for (Product p : products.findAll()) {
            List<DailySale> history = sales.findByProductOrderByDateAsc(p);
            if (history.isEmpty()) continue;
            Model m = history.size() >= MIN_DAYS ? Model.ridge(history, country) : Model.average(history);
            double demand = m.predict(date, weather, temperature, holiday);
            int rec = (int) Math.max(0, Math.ceil(demand + buffer * m.sd));
            Integer usual = p.getUsualBake() != null ? p.getUsualBake() : recentAverageBaked(history);
            int avoided = usual == null ? 0 : Math.max(0, usual - rec);
            long saving = p.getPrice() == null ? 0 : Math.round(avoided * p.getPrice() * COST_SHARE);
            total += saving;
            items.add(new Item(p.getId(), p.getName(), Math.round(demand * 10) / 10.0, rec, usual, avoided, saving,
                    Math.round(m.mae * 10) / 10.0, history.size(), m.method));
        }
        return new Forecast(date, weather, temperature, holiday, buffer, items, total, source);
    }

    private static Integer recentAverageBaked(List<DailySale> history) {
        List<Integer> baked = history.subList(Math.max(0, history.size() - 28), history.size()).stream()
                .map(DailySale::getBaked).filter(b -> b != null).toList();
        return baked.isEmpty() ? null : (int) Math.round(baked.stream().mapToInt(Integer::intValue).average().orElse(0));
    }

    // ---------- модель ----------

    static final class Model {
        double[] w;
        double sd, mae;
        double meanTemp, rainShare, cloudShare;
        String method;
        double[] byWeekday; // для запасного варианта «среднее»

        static Model ridge(List<DailySale> rows, Country country) {
            Model m = new Model();
            m.method = "ridge";
            m.meanTemp = rows.stream().filter(r -> r.getTemperature() != null).mapToInt(DailySale::getTemperature).average().orElse(0);
            long withWeather = rows.stream().filter(r -> r.getWeather() != null).count();
            m.rainShare = withWeather == 0 ? 0 : rows.stream().filter(r -> r.getWeather() == Weather.RAIN).count() / (double) withWeather;
            m.cloudShare = withWeather == 0 ? 0 : rows.stream().filter(r -> r.getWeather() == Weather.CLOUD).count() / (double) withWeather;

            double[][] x = new double[rows.size()][];
            double[] y = new double[rows.size()];
            for (int i = 0; i < rows.size(); i++) {
                DailySale r = rows.get(i);
                x[i] = m.features(r.getDate(), r.getWeather(), r.getTemperature(), country.isHoliday(r.getDate()));
                y[i] = r.getSold();
            }
            int k = x[0].length;
            double[][] a = new double[k][k];
            double[] b = new double[k];
            for (int n = 0; n < x.length; n++)
                for (int i = 0; i < k; i++) {
                    b[i] += x[n][i] * y[n];
                    for (int j = 0; j < k; j++) a[i][j] += x[n][i] * x[n][j];
                }
            for (int i = 1; i < k; i++) a[i][i] += LAMBDA; // свободный член не штрафуем
            m.w = solve(a, b);

            double se = 0, ae = 0;
            for (int n = 0; n < x.length; n++) {
                double e = y[n] - Math.max(0, dot(m.w, x[n]));
                se += e * e;
                ae += Math.abs(e);
            }
            m.sd = Math.sqrt(se / Math.max(1, x.length - k));
            m.mae = ae / x.length;
            return m;
        }

        static Model average(List<DailySale> rows) {
            Model m = new Model();
            m.method = "average";
            m.byWeekday = new double[7];
            int[] cnt = new int[7];
            double all = rows.stream().mapToInt(DailySale::getSold).average().orElse(0);
            for (DailySale r : rows) {
                int d = r.getDate().getDayOfWeek().getValue() - 1;
                m.byWeekday[d] += r.getSold();
                cnt[d]++;
            }
            for (int d = 0; d < 7; d++) m.byWeekday[d] = cnt[d] == 0 ? all : m.byWeekday[d] / cnt[d];
            double se = 0, ae = 0;
            for (DailySale r : rows) {
                double e = r.getSold() - m.byWeekday[r.getDate().getDayOfWeek().getValue() - 1];
                se += e * e;
                ae += Math.abs(e);
            }
            m.sd = Math.sqrt(se / rows.size());
            m.mae = ae / rows.size();
            return m;
        }

        double predict(LocalDate date, Weather weather, Integer temp, boolean holiday) {
            if (byWeekday != null) return byWeekday[date.getDayOfWeek().getValue() - 1];
            return Math.max(0, dot(w, features(date, weather, temp, holiday)));
        }

        /** [1, пн..сб (вс — базовый), дождь, облачно, праздник, температура/10]. Нет погоды или температуры — подставляем средние. */
        double[] features(LocalDate date, Weather weather, Integer temp, boolean holiday) {
            double[] f = new double[11];
            f[0] = 1;
            int dow = date.getDayOfWeek().getValue(); // 1 = пн … 7 = вс
            if (dow < 7) f[dow] = 1;
            f[7] = weather == null ? rainShare : weather == Weather.RAIN ? 1 : 0;
            f[8] = weather == null ? cloudShare : weather == Weather.CLOUD ? 1 : 0;
            f[9] = holiday ? 1 : 0;
            f[10] = (temp == null ? meanTemp : temp) / 10.0;
            return f;
        }
    }

    static double dot(double[] w, double[] x) {
        double s = 0;
        for (int i = 0; i < w.length; i++) s += w[i] * x[i];
        return s;
    }

    /** Метод Гаусса с выбором главного элемента. */
    static double[] solve(double[][] a, double[] b) {
        int n = b.length;
        double[][] m = new double[n][n + 1];
        for (int i = 0; i < n; i++) {
            System.arraycopy(a[i], 0, m[i], 0, n);
            m[i][n] = b[i];
        }
        for (int c = 0; c < n; c++) {
            int p = c;
            for (int r = c + 1; r < n; r++) if (Math.abs(m[r][c]) > Math.abs(m[p][c])) p = r;
            double[] t = m[c];
            m[c] = m[p];
            m[p] = t;
            if (Math.abs(m[c][c]) < 1e-12) continue;
            for (int r = 0; r < n; r++) {
                if (r == c) continue;
                double f = m[r][c] / m[c][c];
                for (int k = c; k <= n; k++) m[r][k] -= f * m[c][k];
            }
        }
        double[] x = new double[n];
        for (int i = 0; i < n; i++) x[i] = Math.abs(m[i][i]) < 1e-12 ? 0 : m[i][n] / m[i][i];
        return x;
    }
}
