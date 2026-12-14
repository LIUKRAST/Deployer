package net.liukrast.deployer.lib.mixinExtensions;

import net.liukrast.deployer.lib.logistics.packager.StockInventoryType;
import net.liukrast.deployer.lib.logistics.stockTicker.GenericOrderContained;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

@ApiStatus.Internal
public interface TCBEExtension {
    <K,V,H> GenericOrderContained<V> deployer$getEncodedRequest(StockInventoryType<K,V,H> type);
    Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> deployer$getAllEncodedRequests();
    void deployer$setAllEncodedRequests(Map<StockInventoryType<?,?,?>, GenericOrderContained<?>> requests);
}
