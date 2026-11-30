package com.mercuriusxeno.goo.client.workbench;

import com.mercuriusxeno.goo.type.GooTypes;
import org.jspecify.annotations.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * What the expression builder offers where a value is read, so every choice it shows is one the game's evaluator
 * accepts and none ends in an error (decision expression-builder-composes-every-form-without-typing). The game reads
 * a prefab before any item and each prefab after every prefab it reads, wherever it sits, so a prefab lists every
 * other prefab and no item
 * (decision prefabs-resolve-by-dependency-graph-conversions-alone-stay-ordered). A whole value is one of two sorts: a number, summing numbers and number prefabs, or a goo value, summing
 * items and per-type prefabs, which the game cannot add a bare number to, so the number sort is a prefab's alone.
 * A number stands unscaled, a reference offers a factor, and a factor is never 0.
 */
final class BuilderGrammar {
    /** A whole value summing numbers and number prefabs. */
    static final String NUMBER_SORT = ExpressionBuilder.NUMBER_SORT;
    /** A whole value summing items and per-type prefabs. */
    static final String GOO_SORT = "goo";
    private static final Pattern DIGITS = Pattern.compile("\\d{0,9}");
    private static final Pattern ZERO = Pattern.compile("0+");
    private static final Pattern MIXED_TYPING = Pattern.compile("\\d{0,9}(?: \\d{0,9})?(?:/\\d{0,9})?");

    private final boolean prefab;
    private final List<Prefab> readable;
    // The one goo type an ability's cost holds, null for a value of any type.
    private final @Nullable String oneType;

    /**
     * One prefab the value may read.
     *
     * @param name    its name
     * @param perType whether it holds an amount per goo type rather than one number
     */
    record Prefab(String name, boolean perType) {
    }

    /**
     * How a term's factor shows.
     */
    enum Factor {
        /** A term with no factor shows none, 1x implied (decision one-x-is-implied-so-an-unscaled-term-draws-no-ratio). */
        HIDDEN,
        /** A factor other than 1 shows with its operation. */
        SHOWN
    }

    private BuilderGrammar(boolean prefab, List<Prefab> readable) {
        this(prefab, readable, null);
    }

    private BuilderGrammar(boolean prefab, List<Prefab> readable, @Nullable String oneType) {
        this.prefab = prefab;
        this.readable = List.copyOf(readable);
        this.oneType = oneType;
    }

    /**
     * An ability's cost, built like a by-type value that can only accept one type, the ability's own, so an item or a
     * per-type prefab in it contributes its amount of that type
     * (decision ability-cost-builds-as-a-one-type-by-type-value).
     *
     * @param prefabs every prefab, in the file's order
     * @param type    the ability's goo type id
     * @return the grammar of the cost, one row of the type, reading numbers, items and every prefab
     */
    static BuilderGrammar forOneType(List<Prefab> prefabs, String type) {
        return new BuilderGrammar(false, prefabs, type);
    }

    /**
     * @return the goo types a row may hold: the ability's own alone for a cost, every type otherwise
     */
    Set<String> offeredTypes() {
        if (oneType != null) {
            return Set.of(oneType);
        }
        return GooTypes.order().stream().map(GooTypes::id).collect(Collectors.toUnmodifiableSet());
    }

    /**
     * @param builder the value
     * @return the goo types the row and add-type pickers hide: the types its rows hold, and for a cost every type but
     *     the ability's own
     */
    Set<String> hiddenTypes(ExpressionBuilder builder) {
        Set<String> hidden = new HashSet<>(heldTypes(builder));
        if (oneType != null) {
            GooTypes.order().stream().map(GooTypes::id).filter(type -> !type.equals(oneType)).forEach(hidden::add);
        }
        return Set.copyOf(hidden);
    }

    /**
     * A term may read any goo type its item or prefab holds, a cost's term too, which counts what it reads as the
     * ability's own type (decision ability-cost-builds-as-a-one-type-by-type-value).
     *
     * @return the goo types a term's member picker hides: none
     */
    Set<String> memberHidden() {
        return Set.of();
    }

    /**
     * @param prefabs every prefab, in the file's order
     * @return the grammar of an item's or group's value, which reads every prefab and items
     */
    static BuilderGrammar forItems(List<Prefab> prefabs) {
        return new BuilderGrammar(false, prefabs);
    }

    /**
     * @param prefabs every prefab, in the file's order
     * @param edited  the prefab whose value is edited
     * @return the grammar of that prefab's value, which reads every prefab but itself
     */
    static BuilderGrammar forPrefab(List<Prefab> prefabs, String edited) {
        return new BuilderGrammar(true, prefabs.stream().filter(each -> !each.name().equals(edited)).toList());
    }

    /**
     * @return whether the value reads items
     */
    boolean readsItems() {
        return !prefab;
    }

    /**
     * @return the number prefabs the value may read
     */
    List<String> scalarPrefabs() {
        return readable.stream().filter(each -> !each.perType()).map(Prefab::name).toList();
    }

    /**
     * @return the per-type prefabs the value may read
     */
    List<String> perTypePrefabs() {
        return readable.stream().filter(Prefab::perType).map(Prefab::name).toList();
    }

    /**
     * @return whether the value may be one number, which only a prefab may
     */
    boolean offersNumberKind() {
        return prefab;
    }

    /**
     * @return whether the value may be a goo value summed from others, which a prefab may only where another
     *         per-type prefab stands
     */
    boolean offersGooKind() {
        // ability-cost-builds-as-a-one-type-by-type-value: a cost is by type alone
        return oneType == null && (!prefab || !perTypePrefabs().isEmpty());
    }

    /**
     * @param builder the value
     * @return its whole terms' sort: a goo value where it reads an item or a per-type prefab, a number otherwise
     */
    String sortOf(ExpressionBuilder builder) {
        if (!prefab) {
            return GOO_SORT;
        }
        Set<String> perType = Set.copyOf(perTypePrefabs());
        return readsPerType(builder.terms(), perType) ? GOO_SORT : NUMBER_SORT;
    }

    private static boolean readsPerType(List<ExpressionBuilder.Piece> pieces, Set<String> perType) {
        return pieces.stream().anyMatch(piece -> switch (piece.operand()) {
            case ExpressionBuilder.Ref ref -> ref.kind() == SearchDropdown.Kind.ITEM || perType.contains(ref.id());
            case ExpressionBuilder.Nest nest -> readsPerType(nest.pieces(), perType);
            default -> false;
        });
    }

    /**
     * @param sort the whole terms' sort
     * @return whether a term may be a bare number
     */
    boolean termTakesNumbers(String sort) {
        return NUMBER_SORT.equals(sort);
    }

    /**
     * @param sort the whole terms' sort
     * @return the prefabs a term may relate to
     */
    List<String> termPrefabs(String sort) {
        return NUMBER_SORT.equals(sort) ? scalarPrefabs() : perTypePrefabs();
    }

    /**
     * @param sort the whole terms' sort
     * @return whether a term may relate to an item
     */
    boolean termTakesItems(String sort) {
        return GOO_SORT.equals(sort) && readsItems();
    }

    /**
     * @param sort the whole terms' sort
     * @return whether a term may take one goo type of what it relates to, which only a goo value's term may
     */
    boolean memberOptional(String sort) {
        return GOO_SORT.equals(sort);
    }

    /**
     * @param builder the value
     * @return the goo types its rows hold, which the picker hides
     */
    static Set<String> heldTypes(ExpressionBuilder builder) {
        Set<String> held = new HashSet<>();
        builder.rows().forEach(row -> held.add(row.type()));
        return Set.copyOf(held);
    }

    /**
     * @param piece a term
     * @return whether the bay's x and / scale it: a reference or a parenthetical, never a bare number, which the
     *     grammar scales not (decision x-and-slash-drag-from-the-bay-onto-a-term)
     */
    static boolean takesFactor(ExpressionBuilder.Piece piece) {
        return piece.operand() instanceof ExpressionBuilder.Ref || piece.operand() instanceof ExpressionBuilder.Nest;
    }

    /**
     * @param piece a term
     * @return how its factor shows
     */
    static Factor factorOf(ExpressionBuilder.Piece piece) {
        return piece.isUnscaled() ? Factor.HIDDEN : Factor.SHOWN;
    }

    /**
     * @param typed       what the number box holds
     * @param refusesZero whether the box refuses a 0, as a conversion formula's ratio does; a term's factor box takes
     *                    one, which erases its side (decision factor-left-at-one-or-set-to-one-or-zero-erases-its-segment)
     * @return whether the box takes it: digits alone, and no 0 where the box refuses one
     */
    static boolean acceptsTyped(String typed, boolean refusesZero) {
        return DIGITS.matcher(typed).matches() && !(refusesZero && ZERO.matcher(typed).matches());
    }

    /**
     * @param typed the term number box's text after a key
     * @return whether the box takes it: a whole, a fraction or a whole then a space and a fraction, each part as it
     *     is typed (decision number-box-takes-a-mixed-number)
     */
    static boolean acceptsTypedMixed(String typed) {
        return MIXED_TYPING.matcher(typed).matches();
    }
}
