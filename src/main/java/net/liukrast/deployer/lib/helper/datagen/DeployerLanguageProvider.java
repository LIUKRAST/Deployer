package net.liukrast.deployer.lib.helper.datagen;

import net.liukrast.constants.LanguageHelper;
import net.minecraft.world.level.ItemLike;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * {@link LanguageHelper} for Deployer addons, kept for the mods built against Deployer 1.0.
 * New code can implement {@link LanguageHelper} directly; {@link DeployerLanguageProviderImpl} is the NeoForge base.
 */
public interface DeployerLanguageProvider extends LanguageHelper {

    void addI(String key, String value);

    @Override
    default void add(String key, String value) {
        addI(key, value);
    }

    @Override
    default ShiftBuilder addShiftSummary(ItemLike key, String summary) {
        return new ShiftBuilder(key, summary, this::addI);
    }

    @Override
    default RepetitiveBuilder addRepetitive(String repetitiveKey) {
        return new RepetitiveBuilder(repetitiveKey, this::addI);
    }

    @Override
    default RepetitiveBuilder addRepetitiveDefault(String repetitiveKey, String additionalKey, String value) {
        return new RepetitiveBuilder(repetitiveKey, this::addI, additionalKey, value);
    }

    class ShiftBuilder extends LanguageHelper.ShiftBuilder {
        private ShiftBuilder(ItemLike key, String summary, BiConsumer<String, String> adder) {
            super(key, summary, adder);
        }
    }

    class RepetitiveBuilder extends LanguageHelper.RepetitiveBuilder {
        private RepetitiveBuilder(String repetitiveKey, BiConsumer<String, String> adder) {
            super(repetitiveKey, adder);
        }

        private RepetitiveBuilder(String repetitiveKey, BiConsumer<String, String> adder, String additionalKey, String value) {
            super(repetitiveKey, adder, additionalKey, value);
        }

        @Override
        public RepetitiveBuilder add(String key, String value) {
            super.add(key, value);
            return this;
        }

        @Override
        public RepetitiveBuilder add(Function<String, String> keyFunc, String value) {
            super.add(keyFunc, value);
            return this;
        }

        @Override
        public RepetitiveBuilder setCounter(int count) {
            super.setCounter(count);
            return this;
        }
    }
}
