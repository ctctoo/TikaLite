package com.tikalite.service;

import java.util.Map;

public record ConvertResult(String filename, String markdown, Map<String, String> metadata) {
}
