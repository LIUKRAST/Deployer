package net.liukrast.deployer.lib;

import net.minecraftforge.common.ForgeConfigSpec;

public class DeployerConfig {
    private DeployerConfig() {}

    public static class Client {
        private Client() {}
        private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

        public static final ForgeConfigSpec.BooleanValue CAPES = BUILDER
                .comment("Shows Deployer supporter capes. When enabled, the UUID of each player whose cape is drawn is sent once per game session to api.liukrast.net")
                .define("capes", true);

        static final ForgeConfigSpec SPEC = BUILDER.build();
    }

    public static class Server {
        private Server() {}
        private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

        public static final ForgeConfigSpec.IntValue FACTORY_PANEL_MAX_CYCLES_PER_TICK = BUILDER
                .comment("Determines how many times a factory panel can be updated in the same tick. Further updates are delivered on the next tick")
                .defineInRange("factoryPanelMaxCyclesPerTick", 16, 0, Integer.MAX_VALUE);

        static final ForgeConfigSpec SPEC = BUILDER.build();
    }
}
