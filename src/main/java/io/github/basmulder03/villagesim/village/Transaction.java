package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One change of a village treasury.
 *
 * @param amount what the treasury gained; negative when it paid
 * @param reason a translation key suffix, {@code transaction.villagesim.<reason>}
 * @param who    name of the villager or player on the other side
 */
public record Transaction(long amount, String reason, String who) {
    public static final Codec<Transaction> CODEC = RecordCodecBuilder.create(entry -> entry.group(
            Codec.LONG.fieldOf("amount").forGetter(Transaction::amount),
            Codec.STRING.fieldOf("reason").forGetter(Transaction::reason),
            Codec.STRING.fieldOf("who").forGetter(Transaction::who))
            .apply(entry, Transaction::new));
}
