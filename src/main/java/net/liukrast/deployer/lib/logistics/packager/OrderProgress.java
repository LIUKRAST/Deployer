package net.liukrast.deployer.lib.logistics.packager;

import com.simibubi.create.content.logistics.box.PackageItem;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/**
 * How far the packages of one order have been found. Create asks after every package whether the order is complete and
 * starts from the first one each time, which takes longer than a tick for orders of some hundred packages. This goes on
 * from the package that was missing.
 * */
@ApiStatus.Internal
public final class OrderProgress {
    /** As many links, and packages of one link, as Create looks for */
    private static final int LIMIT = 1000;

    private final List<ItemStack> boxes;
    private final Long2ObjectOpenHashMap<Fragment> found = new Long2ObjectOpenHashMap<>();
    private int read;
    private int link;
    private int fragment;
    private boolean finalLink;

    public OrderProgress(List<ItemStack> boxes) {
        this.boxes = boxes;
    }

    /** @return whether this still belongs to the list, to which packages are only added */
    public boolean follows(List<ItemStack> boxes) {
        return this.boxes == boxes && read <= boxes.size();
    }

    /** @return whether a package is still missing */
    public boolean isMissingPackages() {
        for (; read < boxes.size(); read++) {
            ItemStack box = boxes.get(read);
            // The first of several alike counts, as in Create
            if (PackageItem.hasFragmentData(box))
                found.putIfAbsent(key(PackageItem.getLinkIndex(box), PackageItem.getIndex(box)), new Fragment(PackageItem.isFinal(box), PackageItem.isFinalLink(box)));
        }
        while (fragment > 0 || link < LIMIT && !finalLink) {
            var next = found.get(key(link, fragment));
            if (next == null) return true;
            finalLink = next.isFinalLink();
            if (next.isFinal() || ++fragment == LIMIT) {
                fragment = 0;
                link++;
            }
        }
        return false;
    }

    private record Fragment(boolean isFinal, boolean isFinalLink) {}

    private static long key(int link, int fragment) {
        return (long) link << 32 | fragment & 0xFFFFFFFFL;
    }
}
