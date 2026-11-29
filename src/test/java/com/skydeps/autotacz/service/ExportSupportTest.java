package com.skydeps.autotacz.service;

import com.skydeps.autotacz.config.StarterConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExportSupportTest {

    @Test
    @DisplayName("默认清单地址与 StarterConfig 一致且包含备用地址")
    void resolvesDefaultAndFallbackManifests() {
        List<URI> uris = ExportSupport.resolveManifestUris(null);

        assertEquals(URI.create(StarterConfig.DEFAULT_MANIFEST), uris.get(0));
        assertEquals(1 + StarterConfig.FALLBACK_MANIFESTS.size(), uris.size());
        assertEquals(URI.create(StarterConfig.FALLBACK_MANIFESTS.get(0)), uris.get(1));
    }

    @Test
    @DisplayName("指定自定义清单地址时不混入官方备用地址")
    void resolvesCustomManifestOnly() {
        List<URI> uris = ExportSupport.resolveManifestUris("  http://127.0.0.1:8977/packs.json  ");

        assertEquals(List.of(URI.create("http://127.0.0.1:8977/packs.json")), uris);
    }
}
