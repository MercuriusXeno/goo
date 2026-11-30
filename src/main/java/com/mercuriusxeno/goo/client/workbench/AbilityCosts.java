package com.mercuriusxeno.goo.client.workbench;

import com.google.gson.JsonObject;
import com.mercuriusxeno.goo.ability.program.Expr;
import com.mercuriusxeno.goo.ability.program.HostVariables;
import com.mercuriusxeno.goo.type.GooTypes;
import org.jspecify.annotations.Nullable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An ability's cost between the ability's JSON and the builder: the JSON's expression, each item id and $prefab read
 * at its value in the ability's own goo type or in the type a dot after it marks, shows as a by-type value of the
 * ability's one type, its items and per-type prefabs naming the type they read as base_values spells it; the
 * builder's text writes back as the expression, each product spelled with its * and the ability's own type dropped
 * (decision ability-cost-builds-as-a-one-type-by-type-value).
 */
final class AbilityCosts {
    // An item id, namespaced or bare as base_values spells a vanilla item, or a $prefab, as the cost expression spells
    // it, each with the dot and goo type it reads where it reads another, or a decimal number, which the builder reads
    // as the fraction it writes; a bare name a call follows is the call's function, no item.
    private static final Pattern REFERENT = Pattern.compile(
            "\\$[A-Za-z0-9_]++(?:\\.[a-z0-9_]++)?+|[A-Za-z_][A-Za-z0-9_]*+:[A-Za-z0-9_/]++(?:\\.[a-z0-9_]++)?+"
                    + "|[a-z_][a-z0-9_/]*+(?:\\.[a-z0-9_]++)?+(?![a-z0-9_/:.]|\\s*+\\()|\\d++\\.\\d++");
    private static final String FRACTION_BAR = "/";
    private static final char PREFAB_MARK = '$';
    private static final String TYPE_MARK = ".";
    private static final String TIMES = " * ";
    private static final String DIVIDE = " / ";
    private static final String OPEN = "(";
    private static final String CLOSE = ")";
    private static final String MINUS = "-";
    private static final String HOLDS_NO = " holds no ";
    private static final String NO_TEXT = "";

    private AbilityCosts() {
    }

    /**
     * @param source         the cost as the ability's JSON writes it, a number or an expression
     * @param type           the ability's goo type id
     * @param perTypePrefabs the prefabs holding an amount per goo type, which name the type; a scalar prefab reads
     *                       its one number
     * @return the cost as the builder reads it, one row of the type
     */
    static String shown(String source, String type, Set<String> perTypePrefabs) {
        Matcher referents = REFERENT.matcher(source);
        StringBuilder typed = new StringBuilder();
        while (referents.find()) {
            String referent = referents.group();
            referents.appendReplacement(typed, Matcher.quoteReplacement(typedReferent(referent, type, perTypePrefabs)));
        }
        referents.appendTail(typed);
        JsonObject row = new JsonObject();
        row.addProperty(type, typed.toString());
        return row.toString();
    }

    // A referent naming the type, a scalar prefab as it is, and a decimal as its fraction: 12.5 reads 25/2.
    private static String typedReferent(String referent, String type, Set<String> perTypePrefabs) {
        if (Character.isDigit(referent.charAt(0))) {
            BigDecimal decimal = new BigDecimal(referent).stripTrailingZeros();
            int places = Math.max(0, decimal.scale());
            BigInteger numerator = decimal.movePointRight(places).toBigIntegerExact();
            BigInteger denominator = BigInteger.TEN.pow(places);
            BigInteger common = numerator.gcd(denominator);
            BigInteger reducedDenominator = denominator.divide(common);
            return reducedDenominator.equals(BigInteger.ONE) ? numerator.divide(common).toString()
                    : numerator.divide(common) + FRACTION_BAR + reducedDenominator;
        }
        boolean prefab = referent.charAt(0) == PREFAB_MARK;
        boolean marked = markedType(referent) != null;
        return marked || prefab && !perTypePrefabs.contains(referent.substring(1)) ? referent
                : referent + TYPE_MARK + type;
    }

    /**
     * The goo type a cost's referent reads, marked after a dot as tnt.unstable marks unstable.
     * decision ability-cost-builds-as-a-one-type-by-type-value
     *
     * @param referent a cost's item or prefab as the expression spells it
     * @return the type its mark names, null where it names none and reads the ability's own
     */
    private static @Nullable String markedType(String referent) {
        int mark = referent.lastIndexOf(TYPE_MARK);
        return mark < 0 || GooTypes.known(referent.substring(mark + 1)) == null ? null
                : referent.substring(mark + 1);
    }

    // The item or prefab a cost's referent reads, its type mark dropped.
    private static String unmarked(String referent) {
        return markedType(referent) == null ? referent : referent.substring(0, referent.lastIndexOf(TYPE_MARK));
    }

    /**
     * @param written what the builder wrote
     * @param type    the ability's goo type id
     * @return the cost expression the ability's JSON reads, a referent reading another type marked with it, empty
     *     where the builder holds no row of the type alone
     */
    static Optional<String> written(String written, String type) {
        Optional<ExpressionTerms.Value> value = ExpressionTerms.parseShown(written);
        if (value.isEmpty() || !(value.get() instanceof ExpressionTerms.PerType perType)
                || perType.rows().size() != 1 || !perType.rows().getFirst().type().equals(type)) {
            return Optional.empty();
        }
        return Optional.ofNullable(sumText(perType.rows().getFirst().sum(), type));
    }

    // The sum as the cost expression spells it, null where a referent reads another type.
    private static @Nullable String sumText(ExpressionTerms.Sum sum, String type) {
        StringBuilder text = new StringBuilder();
        for (ExpressionTerms.Term term : sum.terms()) {
            text.append(term.join().gap());
            for (ExpressionTerms.Factor factor : term.factors()) {
                String atom = atomText(factor.atom(), type);
                if (atom == null) {
                    return null;
                }
                text.append(gapOf(factor.scale())).append(atom);
            }
        }
        return text.toString();
    }

    private static String gapOf(ExpressionTerms.Scale scale) {
        return switch (scale) {
            case FIRST -> NO_TEXT;
            case IMPLICIT, TIMES -> TIMES;
            case DIVIDE -> DIVIDE;
        };
    }

    private static @Nullable String atomText(ExpressionTerms.Atom atom, String type) {
        return switch (atom) {
            case ExpressionTerms.Number number -> number.digits();
            case ExpressionTerms.Item item -> referentText(item.id(), item.type(), type);
            case ExpressionTerms.Prefab prefab -> referentText(PREFAB_MARK + prefab.name(), prefab.type(), type);
            case ExpressionTerms.Group group -> around(OPEN, sumText(group.sum(), type), CLOSE);
            case ExpressionTerms.Negated negated -> around(MINUS, atomText(negated.atom(), type), NO_TEXT);
        };
    }

    // A referent reading the ability's type writes bare, and one reading another writes that type's mark.
    private static String referentText(String spelled, @Nullable String read, String type) {
        return read == null || read.equals(type) ? spelled : spelled + TYPE_MARK + read;
    }

    private static @Nullable String around(String before, @Nullable String inner, String after) {
        return inner == null ? null : before + inner + after;
    }

    /**
     * @param source the cost expression
     * @param type   the ability's goo type id
     * @param worth  each item's or prefab's resolved amounts by goo type, empty where none resolves
     * @return one line for each item or per-type prefab the cost reads that holds none of the type, as "stem holds no
     *     leaf" reads where a value reads it; a referent resolving to nothing names nothing the manager can know
     */
    static List<String> lacking(String source, String type, Function<ExpressionBuilder.Ref, Map<String, String>> worth) {
        List<String> lines = new ArrayList<>();
        Expr.parse(source).result().ifPresent(cost -> {
            for (String spelled : new TreeSet<>(cost.variables())) {
                String name = unmarked(spelled);
                String marked = markedType(spelled);
                String read = marked == null ? type : marked;
                ExpressionBuilder.Ref ref = HostVariables.isPrefab(name)
                        ? new ExpressionBuilder.Ref(SearchDropdown.Kind.PREFAB, HostVariables.prefabName(name), read)
                        : new ExpressionBuilder.Ref(SearchDropdown.Kind.ITEM, name, read);
                Map<String, String> held = worth.apply(ref);
                if (!held.isEmpty() && !held.containsKey(read)) {
                    lines.add(name + HOLDS_NO + read);
                }
            }
        });
        return lines;
    }
}
