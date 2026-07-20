package com.somirk.platform.core.file.storage;

import java.io.InputStream;

public interface ObjectStorage {
    StoredObject put(InputStream data, long size, String contentType, String objectKey);

    void delete(String objectKey);

    void testConnection();
}
