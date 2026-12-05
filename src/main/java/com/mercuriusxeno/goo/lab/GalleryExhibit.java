package com.mercuriusxeno.goo.lab;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.PillarStyle;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchGateways;
import com.mercuriusxeno.goo.lunar.MariaFormations.Formation;
import com.mercuriusxeno.goo.lunar.MariaSite;
import com.mercuriusxeno.goo.lunar.RuinFields;
import com.mercuriusxeno.goo.lunar.WarrenRuinShapes.Shape;

/**
 * What a gallery entry places in its plot, named without the game's registries, and the goo key it shows: the
 * structure key the gallery guard holds every goo structure to, or the warren ruin feature its grid lays.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 * decision thread-landing-a-structure-adds-it-to-the-gallery
 */
public sealed interface GalleryExhibit {

    /**
     * The goo key this exhibit shows.
     *
     * @return the key, such as {@code goo:meteorite}
     */
    String shows();

    /**
     * One template of the goo:lunar_ruin pool, placed through its pool element.
     *
     * @param template the template's id, such as {@code goo:lunar_ruin/vault}
     */
    record BasinRuin(String template) implements GalleryExhibit {
        /** The basin ruins' structure. */
        static final String STRUCTURE = "goo:lunar_ruin";

        @Override
        public String shows() {
            return STRUCTURE;
        }
    }

    /**
     * A lunar landmark structure, its one piece stood on the plot's ground.
     *
     * @param structure the structure's id, such as {@code goo:meteorite}
     */
    record Landmark(String structure) implements GalleryExhibit {
        @Override
        public String shows() {
            return structure;
        }
    }

    /**
     * One site of maria, its piece stood on the plot's ground, its tube running along x.
     * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
     *
     * @param site the site it builds
     * @param seed the site's seed, which sizes and dresses it
     */
    record OnMaria(MariaSite site, long seed) implements GalleryExhibit {
        /** Maria's sites' structure. */
        static final String STRUCTURE = "goo:maria_site";

        @Override
        public String shows() {
            return STRUCTURE;
        }
    }

    /**
     * One building of eldritch ground's city, stood on the plot's ground with its door facing south.
     * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
     *
     * @param varietal the hut it builds
     * @param seed     the building's seed, which sizes and dresses it
     * @param span     a row's hut count, or how far east of its origin a cathedral reaches; one for every other building
     */
    record CityBuilding(BuildingVarietal varietal, long seed, int span) implements GalleryExhibit {
        /** The city's structure. */
        static final String STRUCTURE = "goo:eldritch_city";

        @Override
        public String shows() {
            return STRUCTURE;
        }
    }

    /**
     * One of maria's basalt formations, laid round the plot's centre on its ground.
     * decision maria-basalt-forms-ridges-columns-flow-fronts-and-domes
     *
     * @param kind the formation
     * @param seed its seed, which shapes it
     */
    record MariaFormation(Formation kind, long seed) implements GalleryExhibit {
        /** Maria's formations' feature type. */
        static final String FEATURE = "goo:maria_formation";

        @Override
        public String shows() {
            return FEATURE;
        }
    }

    /**
     * One gateway of eldritch ground's city, its arch running along x over a short tile road running north and south.
     * decision eldritch-gateways-come-as-plain-tech-and-broken
     *
     * @param kind the gateway
     */
    record Gateway(EldritchGateways.Kind kind) implements GalleryExhibit {
        @Override
        public String shows() {
            return CityBuilding.STRUCTURE;
        }
    }

    /**
     * One ruin field shape of eldritch ground, laid along x on the plot's ground.
     * decision eldritch-ruin-fields-hold-rubble-foundations-debris-and-scorch
     *
     * @param varietal the shape
     */
    record RuinField(RuinFields.Varietal varietal) implements GalleryExhibit {
        /** The ruin fields' feature type. */
        static final String FEATURE = "goo:eldritch_ruin_field";

        @Override
        public String shows() {
            return FEATURE;
        }
    }

    /**
     * One warrens ruin shape cut from one material throughout, its pillars in one style, unturned.
     *
     * @param shape    the shape
     * @param material the material every part is cut from
     * @param style    the style its pillars are carved in
     */
    record WarrenRuin(Shape shape, AlienMaterial material, PillarStyle style) implements GalleryExhibit {
        /** The warrens ruins' feature type. */
        static final String FEATURE = "goo:warren_ruin";

        @Override
        public String shows() {
            return FEATURE;
        }
    }
}
