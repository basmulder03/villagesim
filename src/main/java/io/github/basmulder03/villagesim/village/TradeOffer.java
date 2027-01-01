package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.data.JsonData;

/**
 * Something the travelling merchant buys.
 *
 * @param item  an item id
 * @param per   how many go for the price
 * @param price coins for those
 * @param keep  how many the village holds on to unless its members say otherwise
 */
public record TradeOffer(String item, int per, int price, int keep) {
    public static final Codec<TradeOffer> CODEC = RecordCodecBuilder.create(offer -> offer.group(
            Codec.STRING.fieldOf("item").forGetter(TradeOffer::item),
            Codec.intRange(1, 64).fieldOf("per").forGetter(TradeOffer::per),
            Codec.intRange(1, 10000).fieldOf("price").forGetter(TradeOffer::price),
            Codec.intRange(0, 100000).fieldOf("keep").forGetter(TradeOffer::keep))
            .apply(offer, TradeOffer::new));

    public static final JsonData<TradeOffer> DATA = new JsonData<>("trade", CODEC);

    /** Percent of the price paid when this many lots were sold recently: a point less per lot, at least half. */
    public static int percent(int glut) {
        return Math.max(50, 100 - glut);
    }

    /** Coins for some lots, rounded up so goods are never taken for nothing. */
    public long pay(int lots, int glut) {
        return ((long) lots * price * percent(glut) + 99) / 100;
    }

    /** How many lots of {@code per} can be sold from {@code stored} without going below {@code kept}. */
    public int lots(int stored, int kept) {
        return Math.max(0, stored - kept) / per;
    }
}
