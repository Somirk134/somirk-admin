package com.somirk.platform.core.message.model;

import java.util.List;

public record PageRecordsView<T>(List<T> records, long total) {
}
