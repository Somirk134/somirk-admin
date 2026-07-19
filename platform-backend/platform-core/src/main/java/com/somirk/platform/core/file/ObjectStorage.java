package com.somirk.platform.core.file;

import java.io.InputStream;

public interface ObjectStorage {
    StoredObject put(String originalName, String contentType, long size, InputStream content) throws Exception;

    record StoredObject(String bucket, String objectKey, String originalName, long size, String contentType) {
    }
}

