package com.freshloop.service.settings;

/**
 * Валюта кафе. Цены хранятся целыми числами в этой валюте; смена валюты сама цены не пересчитывает —
 * для этого при сохранении настроек передаётся курс.
 */
public enum Currency {
    KGS("Кыргызский сом", "сом", 1.0, 10),
    KZT("Казахстанский тенге", "₸", 6.0, 50),
    UZS("Узбекский сум", "сум", 145.0, 1000),
    RUB("Российский рубль", "₽", 1.1, 10);

    private final String title;
    private final String symbol;
    private final double perSom;
    private final int step;

    Currency(String title, String symbol, double perSom, int step) {
        this.title = title;
        this.symbol = symbol;
        this.perSom = perSom;
        this.step = step;
    }

    public String title() { return title; }
    public String symbol() { return symbol; }

    /** Примерно сколько единиц этой валюты в одном соме — только для подсказки курса и демо-цен. */
    public double perSom() { return perSom; }

    /** Примерная цена для демо-данных и примеров в шаблоне: из сомов в эту валюту, «круглым» числом. */
    public int demoPrice(int som) {
        return (int) Math.max(step, Math.round(som * perSom / step) * step);
    }
}
