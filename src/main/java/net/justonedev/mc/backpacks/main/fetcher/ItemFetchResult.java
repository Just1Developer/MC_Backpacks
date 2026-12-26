package net.justonedev.mc.backpacks.main.fetcher;

import java.io.File;
import java.util.List;
import java.util.Objects;

public record ItemFetchResult(File packInfo, List<File> items, ResultType result) {

    public boolean isSuccess() {
        return result == ResultType.SUCCESS;
    }

    public boolean isUpToDate() {
        return result == ResultType.UP_TO_DATE;
    }

    public boolean isError() {
        return result == ResultType.ERROR;
    }

    public void wipe() {
        packInfo.delete();
        items.forEach(File::delete);
        var parent = packInfo.getParentFile();
        var files = parent.listFiles();
        if (parent.isDirectory() && (files == null || files.length == 0)) {
            parent.delete();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ItemFetchResult that)) return false;
        return Objects.equals(packInfo, that.packInfo) && Objects.equals(items, that.items);
    }

    @Override
    public int hashCode() {
        return Objects.hash(packInfo, items);
    }

    public static ItemFetchResult success(File packInfo, List<File> items) {
        return new ItemFetchResult(packInfo, items, ResultType.SUCCESS);
    }

    public static ItemFetchResult upToDate() {
        return new ItemFetchResult(null, List.of(), ResultType.UP_TO_DATE);
    }

    public static ItemFetchResult error() {
        return new ItemFetchResult(null, List.of(), ResultType.ERROR);
    }
}
