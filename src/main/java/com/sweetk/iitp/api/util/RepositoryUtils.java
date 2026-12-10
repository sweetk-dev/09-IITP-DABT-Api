package com.sweetk.iitp.api.util;

public class RepositoryUtils {
    public static StringBuilder addQueryOffset(StringBuilder baseQuery, int offset, int size) {
        if (baseQuery == null) return null;
        return baseQuery.append(" OFFSET ").append(offset).append(" LIMIT ").append(size);
    }

}
