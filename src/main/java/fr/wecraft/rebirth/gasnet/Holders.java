package fr.wecraft.rebirth.gasnet;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chem.GasMix;
import net.minecraft.server.level.ServerLevel;

/** Réservoirs usuels. */
public final class Holders {

    /** Vide spatial : absorbe tout, ne fournit rien. */
    public static final GasHolder VACUUM = new GasHolder() {
        private final GasMix sink = new GasMix();

        @Override
        public GasMix gas() {
            sink.clear();
            return sink;
        }

        @Override
        public double volume() {
            return Double.POSITIVE_INFINITY;
        }

        @Override
        public Object key() {
            return this;
        }

        @Override
        public boolean infinite() {
            return true;
        }
    };

    /** Atmosphère extérieure standard (dimensions non spatiales). */
    public static final GasHolder ATMOSPHERE = new GasHolder() {
        private final GasMix sink = new GasMix();

        @Override
        public GasMix gas() {
            sink.clear();
            return sink;
        }

        @Override
        public double volume() {
            return Double.POSITIVE_INFINITY;
        }

        @Override
        public Object key() {
            return this;
        }

        @Override
        public boolean infinite() {
            return true;
        }

        @Override
        public GasMix ambientPerM3() {
            return GasMix.standardAir(1.0);
        }
    };

    /** L'extérieur d'une dimension : vide spatial ou air standard. */
    public static GasHolder outside(ServerLevel level) {
        if (fr.wecraft.rebirth.nav.PlanetEnv.isPlanet(level) && !CompartmentManager.isVacuumDimension(level)) {
            GasMix perM3 = CompartmentManager.ambientGas(level, 1.0);
            return new GasHolder() {
                private final GasMix sink = new GasMix();

                @Override
                public GasMix gas() {
                    sink.clear();
                    return sink;
                }

                @Override
                public double volume() {
                    return Double.POSITIVE_INFINITY;
                }

                @Override
                public Object key() {
                    return level.dimension();
                }

                @Override
                public boolean infinite() {
                    return true;
                }

                @Override
                public GasMix ambientPerM3() {
                    return perM3;
                }
            };
        }
        return CompartmentManager.isVacuumDimension(level) ? VACUUM : ATMOSPHERE;
    }

    /** Une pièce (compartiment). */
    public static GasHolder compartment(Compartment c, CompartmentManager manager) {
        return new GasHolder() {
            @Override
            public GasMix gas() {
                return c.gas();
            }

            @Override
            public double volume() {
                return Math.max(1, c.volume());
            }

            @Override
            public Object key() {
                return c;
            }

            @Override
            public void changed() {
                manager.setDirty();
            }
        };
    }

    /** Petit volume interne d'une machine ou d'une cuve. */
    public static final class Buffer implements GasHolder {
        private final GasMix gas = new GasMix();
        private final double volume;
        private final Runnable onChanged;

        public Buffer(double volume, Runnable onChanged) {
            this.volume = volume;
            this.onChanged = onChanged;
        }

        @Override
        public GasMix gas() {
            return gas;
        }

        @Override
        public double volume() {
            return volume;
        }

        @Override
        public Object key() {
            return this;
        }

        @Override
        public void changed() {
            onChanged.run();
        }
    }

    /** Égalise complètement deux volumes finis (pression et composition). */
    public static void equalize(GasHolder a, GasHolder b) {
        GasMix all = a.gas().takeFraction(1.0);
        all.addAll(b.gas().takeFraction(1.0));
        double fa = a.volume() / (a.volume() + b.volume());
        a.gas().addAll(all.takeFraction(fa));
        b.gas().addAll(all);
        a.changed();
        b.changed();
    }

    private Holders() {}
}
