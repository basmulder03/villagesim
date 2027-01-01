package io.github.basmulder03.villagesim.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.basmulder03.villagesim.village.TradeOffer;
import io.github.basmulder03.villagesim.village.Transaction;
import io.github.basmulder03.villagesim.village.Loan;
import io.github.basmulder03.villagesim.village.Reputation;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.village.data.WalletStore;
import io.github.basmulder03.villagesim.work.Trade;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Wallets and treasuries. Members see and fill the treasury; only its owner takes money out. */
final class MoneyCommands {
    private static final int SHOWN = 8;

    private MoneyCommands() {
    }

    static int wallet(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Optional<Long> balance = WalletStore.balance(source.getServer(), source.getPlayerOrException().getUUID());
        if (balance.isEmpty()) {
            return fail(source, "commands.villagesim.wallets_unreadable");
        }
        source.sendSuccess(() -> Component.translatable("message.villagesim.wallet", balance.get()), false);
        return 1;
    }

    static int add(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        int coins = IntegerArgumentType.getInteger(context, "coins");
        if (!WalletStore.add(source.getServer(), source.getPlayerOrException().getUUID(), coins)) {
            return fail(source, "commands.villagesim.wallets_unreadable");
        }
        return wallet(context);
    }

    static int treasury(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        Optional<Village> found = VillageMemberCommands.here(source);
        if (found.isEmpty()) {
            return 0;
        }
        Village village = found.get();
        if (village.role(player.getUUID()) == Village.Role.VISITOR && !VillageSimCommand.allowed(source)) {
            return fail(source, "message.villagesim.not_your_village", village.name());
        }
        source.sendSuccess(() -> Component.translatable("message.villagesim.treasury", village.name(),
                village.treasury()), false);
        for (Transaction entry : village.log().subList(Math.max(0, village.log().size() - SHOWN),
                village.log().size())) {
            source.sendSuccess(() -> Component.translatable("transaction.villagesim." + entry.reason(),
                    entry.amount(), entry.who()), false);
        }
        return 1;
    }

    static int transfer(CommandContext<CommandSourceStack> context, boolean deposit) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        int coins = IntegerArgumentType.getInteger(context, "coins");
        Optional<Village> found = VillageMemberCommands.here(source);
        if (found.isEmpty()) {
            return 0;
        }
        Village village = found.get();
        Village.Role role = village.role(player.getUUID());
        if (deposit ? role == Village.Role.VISITOR : role != Village.Role.OWNER) {
            return fail(source, "message.villagesim.not_your_village", village.name());
        }
        if (!deposit && village.treasury() < coins) {
            return fail(source, "message.villagesim.treasury_short", village.treasury());
        }
        if (!WalletStore.add(source.getServer(), player.getUUID(), deposit ? -coins : coins)) {
            return fail(source, "message.villagesim.wallet_short");
        }
        VillageStore.save(source.getServer(), village.withTransaction(deposit ? coins : -coins,
                deposit ? "deposit" : "withdrawal", player.getName().getString()));
        return treasury(context);
    }

    static int loan(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        Optional<Village> found = VillageMemberCommands.here(source);
        if (found.isEmpty()) {
            return 0;
        }
        describeLoan(source, found.get(), player);
        return 1;
    }

    static int borrow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        int coins = IntegerArgumentType.getInteger(context, "coins");
        Optional<Village> found = VillageMemberCommands.here(source);
        if (found.isEmpty()) {
            return 0;
        }
        Village village = found.get();
        Loan loan = village.loans().get(player.getUUID());
        long owed = loan == null ? 0 : loan.owed();
        long limit = Loan.limit(Reputation.rank(Reputation.of(village, player.getUUID())), village.treasury());
        if (loan != null && loan.overdue() || owed + coins > limit) {
            return fail(source, "message.villagesim.loan_refused", Math.max(0, limit - owed));
        }
        if (!WalletStore.add(source.getServer(), player.getUUID(), coins)) {
            return fail(source, "commands.villagesim.wallets_unreadable");
        }
        Map<UUID, Loan> loans = new HashMap<>(village.loans());
        loans.put(player.getUUID(), loan == null ? new Loan(coins, coins, 0) : loan.plus(coins));
        Village after = village.withTransaction(-coins, "loan", player.getName().getString()).withLoans(loans);
        VillageStore.save(source.getServer(), after);
        describeLoan(source, after, player);
        return 1;
    }

    static int repay(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        Optional<Village> found = VillageMemberCommands.here(source);
        if (found.isEmpty()) {
            return 0;
        }
        Village village = found.get();
        Loan loan = village.loans().get(player.getUUID());
        if (loan == null) {
            return fail(source, "message.villagesim.loan_none", village.name());
        }
        long coins = Math.min(loan.owed(), IntegerArgumentType.getInteger(context, "coins"));
        if (!WalletStore.add(source.getServer(), player.getUUID(), -coins)) {
            return fail(source, "message.villagesim.wallet_short");
        }
        Map<UUID, Loan> loans = new HashMap<>(village.loans());
        if (loan.repaid(coins) == null) {
            loans.remove(player.getUUID());
        } else {
            loans.put(player.getUUID(), loan.repaid(coins));
        }
        Village after = village.withTransaction(coins, "repayment", player.getName().getString()).withLoans(loans);
        VillageStore.save(source.getServer(), after);
        describeLoan(source, after, player);
        return 1;
    }

    private static void describeLoan(CommandSourceStack source, Village village, ServerPlayer player) {
        Loan loan = village.loans().get(player.getUUID());
        long limit = Loan.limit(Reputation.rank(Reputation.of(village, player.getUUID())), village.treasury());
        source.sendSuccess(() -> loan == null
                ? Component.translatable("message.villagesim.loan_limit", village.name(), limit)
                : Component.translatable("message.villagesim.loan", village.name(), loan.owed(),
                        Math.max(0, Loan.TERM_DAYS - loan.days())), false);
    }

    static int keepList(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        return VillageMemberCommands.here(source).map(village -> {
            TradeOffer.DATA.all().values().stream().sorted(Comparator.comparing(TradeOffer::item))
                    .forEach(offer -> source.sendSuccess(() -> Component.translatable("message.villagesim.keep",
                            offer.item(), Trade.kept(village, offer), offer.per(), offer.price()), false));
            return 1;
        }).orElse(0);
    }

    static int keep(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        int amount = IntegerArgumentType.getInteger(context, "amount");
        String item = StringArgumentType.getString(context, "item");
        Optional<Village> found = VillageMemberCommands.here(source);
        if (found.isEmpty()) {
            return 0;
        }
        Village village = found.get();
        if (village.role(player.getUUID()) == Village.Role.VISITOR && !VillageSimCommand.allowed(source)) {
            return fail(source, "message.villagesim.not_your_village", village.name());
        }
        Optional<TradeOffer> offer = TradeOffer.DATA.all().values().stream()
                .filter(candidate -> candidate.item().equals(item)).findFirst();
        if (offer.isEmpty()) {
            return fail(source, "message.villagesim.not_traded", item);
        }
        VillageStore.save(source.getServer(), village.withKeep(item, amount));
        source.sendSuccess(() -> Component.translatable("message.villagesim.keep", item, amount,
                offer.get().per(), offer.get().price()), false);
        return 1;
    }

    static int merchant(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        return VillageMemberCommands.here(source)
                .map(village -> Trade.arrive(source.getLevel(), village).isPresent() ? 1 : 0).orElse(0);
    }

    private static int fail(CommandSourceStack source, String key, Object... arguments) {
        source.sendFailure(Component.translatable(key, arguments));
        return 0;
    }
}
