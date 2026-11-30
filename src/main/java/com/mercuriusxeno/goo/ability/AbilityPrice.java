package com.mercuriusxeno.goo.ability;

import com.mercuriusxeno.goo.ability.program.Expr;
import com.mercuriusxeno.goo.ability.program.ExprNode;
import com.mercuriusxeno.goo.ability.program.ExprOperator;
import com.mercuriusxeno.goo.ability.program.HostVariables;
import com.mercuriusxeno.goo.ability.program.Step;
import com.mercuriusxeno.goo.ability.program.Variables;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValue;
import com.mercuriusxeno.goo.data.GooValueTable;
import com.mercuriusxeno.goo.data.IGooValueLookup;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import com.mojang.serialization.DataResult;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A cost or an upkeep as an ability's JSON writes it: a number of mB, or an expression in which each item id and each
 * $prefab, spelled as base_values spells them, reads its value in the ability's own goo type, or in the type a dot
 * after it marks, as tnt.unstable reads TNT's unstable value, counted as that many mB of the ability's own type. The price is read
 * when it is charged or shown, since goo values attach after the abilities load.
 * ability-cost-builds-as-a-one-type-by-type-value
 *
 * @param amount the number or the expression
 * @param type   the goo type the expression's items price in, null for an amount naming no item
 */
public record AbilityPrice(Expr amount, @Nullable ResourceKey<GooTypeDefinition> type) {

    /** A price of nothing. */
    public static final AbilityPrice FREE = flat(0);

    private static final String NOT_A_COST = "Ability cost must be an amount of 0 or more, not %s";
    // The most decimal places a number reads exactly at; a longer decimal rounds to this many.
    private static final int DECIMAL_PLACES = 9;
    private static final String NAMES_NO_ITEM = "Ability cost reads '%s', which names no item or $prefab";
    private static final String UNTYPED_ITEMS = "A price naming items needs the goo type they price in";
    private static final char TYPE_MARK = '.';

    /**
     * Refuses an amount naming no type where it reads an item.
     */
    public AbilityPrice {
        if (type == null && !amount.variables().isEmpty()) {
            throw new IllegalArgumentException(UNTYPED_ITEMS);
        }
    }

    /**
     * @param mb the whole mB
     * @return the price of that many mB
     */
    public static AbilityPrice flat(int mb) {
        return new AbilityPrice(Expr.literal(mb), null);
    }

    /**
     * @param amount the number or the expression the JSON wrote
     * @param type   the ability's goo type
     * @return the price, typed whatever its amount reads, so a step's own price beside it reads the same type
     */
    public static AbilityPrice of(Expr amount, ResourceKey<GooTypeDefinition> type) {
        return new AbilityPrice(amount, type);
    }

    /**
     * Accepts a number of non-negative mB, whole or not, or an expression whose every name is an item id, and
     * refuses any other, naming what it read.
     *
     * @param amount the amount as the JSON wrote it
     * @return the amount, or an error naming it
     */
    public static DataResult<Expr> checked(Expr amount) {
        if (amount.source() == null) {
            double mb = amount.evaluate(Variables.NONE);
            return mb >= 0 && mb <= Integer.MAX_VALUE ? DataResult.success(amount)
                    : DataResult.error(() -> NOT_A_COST.formatted(mb));
        }
        return amount.variables().stream().filter(name -> itemNamed(unmarked(name)) == null
                        && !HostVariables.isPrefab(unmarked(name))).findFirst()
                .<DataResult<Expr>>map(name -> DataResult.error(() -> NAMES_NO_ITEM.formatted(name)))
                .orElseGet(() -> DataResult.success(amount));
    }

    /**
     * Accepts a step's own price for one unit as the cost is accepted: a number of non-negative mB, whole or not,
     * or an expression whose every name is an item id or a $prefab, priced in the ability's goo type beside the
     * cost (the operator's ruling: every price field scales the way the cost does).
     * decay-pays-per-block-degraded-and-bite
     * decision ability-cost-builds-as-a-one-type-by-type-value
     *
     * @param amount the amount as the JSON wrote it
     * @return the amount, or an error naming what it reads
     */
    public static DataResult<Expr> checkedUnitPrice(Expr amount) {
        return checked(amount);
    }

    /**
     * @param unitPrice a step's own price for one unit, naming no item
     * @return the exact mB it comes to, never below zero
     */
    public static GooFraction exactUnitPrice(Expr unitPrice) {
        return new AbilityPrice(unitPrice, null).exactIn(GooValueTable.EMPTY);
    }

    /**
     * A step's own price for one unit, priced beside this cost: its numbers as they stand, and each item and
     * $prefab at its value in the ability's goo type, as the cost reads them.
     * decision ability-cost-builds-as-a-one-type-by-type-value
     *
     * @param unitPrice the step's price field
     * @param values    the goo values its items and prefabs read, asked for only where it names one
     * @return the exact mB it comes to, never below zero
     */
    public GooFraction unitPriceIn(Expr unitPrice, Supplier<? extends IGooValueLookup> values) {
        if (unitPrice.variables().isEmpty()) {
            return exactUnitPrice(unitPrice);
        }
        return type == null ? GooFraction.ZERO : new AbilityPrice(unitPrice, type).exactIn(values);
    }

    /**
     * @param values the goo values the items read
     * @return the most whole mB a use may take, the exact price rounded up, whatever remainder the payer holds
     */
    public int in(IGooValueLookup values) {
        return exactIn(values).ceiling();
    }

    /**
     * The price as the exact fraction its numbers and items come to, each item and prefab read at its exact value,
     * a decimal reading as the fraction it writes and a function's answer as its decimal.
     * decision goo-is-an-int-and-only-the-remainder-is-a-fraction
     *
     * @param values the goo values the items read
     * @return the exact mB the price comes to, never below zero
     */
    public GooFraction exactIn(IGooValueLookup values) {
        GooFraction exact = exact(amount.root(), name -> type == null ? GooFraction.ZERO : valueOf(name, values, type));
        return exact.isNegative() ? GooFraction.ZERO : exact;
    }

    /**
     * @param values the goo values the items read, asked for only where the price names an item
     * @return the exact mB the price comes to, never below zero
     */
    public GooFraction exactIn(Supplier<? extends IGooValueLookup> values) {
        return exactIn(amount.variables().isEmpty() ? GooValueTable.EMPTY : values.get());
    }

    /**
     * @param values the goo values the items read, asked for only where the price names an item
     * @return the most whole mB a use may take, the exact price rounded up
     */
    public int in(Supplier<? extends IGooValueLookup> values) {
        return in(amount.variables().isEmpty() ? GooValueTable.EMPTY : values.get());
    }

    private static GooFraction exact(ExprNode node, Function<String, GooFraction> names) {
        return switch (node) {
            case ExprNode.Literal literal -> fractionOf(literal.value());
            case ExprNode.Variable variable -> names.apply(variable.name());
            case ExprNode.Negate negate -> exact(negate.inner(), names).negated();
            case ExprNode.Binary binary -> combined(binary.op(), exact(binary.left(), names),
                    exact(binary.right(), names));
            case ExprNode.Call call -> fractionOf(call.evaluate(name -> OptionalDouble.of(names.apply(name).toDouble())));
        };
    }

    private static GooFraction combined(ExprOperator op, GooFraction left, GooFraction right) {
        return switch (op) {
            case ADD -> left.plus(right);
            case SUBTRACT -> left.minus(right);
            case MULTIPLY -> left.times(right);
            case DIVIDE -> right.isZero() ? GooFraction.ZERO : left.dividedBy(right);
        };
    }

    // A number as the fraction its decimal writes: 12.5 is 25/2.
    private static GooFraction fractionOf(double number) {
        if (!Double.isFinite(number)) {
            return GooFraction.ZERO;
        }
        BigDecimal decimal = BigDecimal.valueOf(number);
        if (decimal.scale() > DECIMAL_PLACES) {
            decimal = decimal.setScale(DECIMAL_PLACES, RoundingMode.HALF_UP);
        }
        decimal = decimal.stripTrailingZeros();
        int places = Math.max(0, decimal.scale());
        return GooFraction.of(decimal.movePointRight(places).longValueExact(), BigDecimal.TEN.pow(places).longValueExact());
    }

    // An item's or a prefab's exact value in the type its name marks, else the ability's own, counted as the
    // ability's own; zero for a name neither holds.
    private static GooFraction valueOf(String name, IGooValueLookup values, ResourceKey<GooTypeDefinition> type) {
        ResourceKey<GooTypeDefinition> marked = typeMarked(name);
        ResourceKey<GooTypeDefinition> read = marked == null ? type : marked;
        String referent = unmarked(name);
        if (HostVariables.isPrefab(referent)) {
            GooFraction prefab = values.prefabs().in(HostVariables.prefabName(referent), read);
            return prefab == null ? GooFraction.ZERO : prefab;
        }
        Identifier item = itemNamed(referent);
        GooValue value = item == null ? null : values.lookup(item);
        return value == null ? GooFraction.ZERO : value.exact(read);
    }

    /**
     * The goo type a cost's name reads of its item or prefab, marked after a dot as tnt.unstable marks unstable.
     * decision ability-cost-builds-as-a-one-type-by-type-value
     *
     * @param name a cost's name
     * @return the type its mark names, null where it names none and reads the ability's own
     */
    private static @Nullable ResourceKey<GooTypeDefinition> typeMarked(String name) {
        int mark = name.lastIndexOf(TYPE_MARK);
        return mark < 0 ? null : GooTypes.known(name.substring(mark + 1));
    }

    // The item or prefab a cost's name reads, its type mark dropped.
    private static String unmarked(String name) {
        return typeMarked(name) == null ? name : name.substring(0, name.lastIndexOf(TYPE_MARK));
    }

    /**
     * The item a name reads as, spelled as base_values spells it: a bare name is a vanilla item, so tnt reads
     * minecraft:tnt (decision ability-cost-builds-as-a-one-type-by-type-value).
     *
     * @param name an expression's name that is no $prefab
     * @return the item id, null where the name is no id
     */
    private static @Nullable Identifier itemNamed(String name) {
        return HostVariables.isPrefab(name) ? null : Identifier.tryParse(name);
    }

    /**
     * The price a caster standing in a level pays for an ability running a program: nothing where a step of the
     * program makes it free there, as End is in the End, and this price elsewhere.
     * decision end-gate-in-the-end-is-free-and-returns-you-where-you-portalled-in
     *
     * @param casterIn the level the caster stands in
     * @param program  the ability's steps
     * @return the price
     */
    public AbilityPrice forCasterIn(ResourceKey<Level> casterIn, List<? extends Step> program) {
        return program.stream().anyMatch(step -> step.freeIn(casterIn)) ? FREE : this;
    }

    /**
     * @return whether the price is a number of zero, costing nothing whatever the values
     */
    public boolean isFree() {
        return isNothing(amount);
    }

    /**
     * @param amount a number or an expression
     * @return whether it is a number of zero
     */
    public static boolean isNothing(Expr amount) {
        return amount.variables().isEmpty() && amount.evaluate(Variables.NONE) == 0;
    }

    /**
     * @return the text the sync payload carries, the expression as written or the number, a fraction as its decimal
     */
    public String source() {
        return amount.source() != null ? amount.source()
                : BigDecimal.valueOf(amount.evaluate(Variables.NONE)).stripTrailingZeros().toPlainString();
    }
}
