package com.skydeps.autotacz.service;

import com.skydeps.autotacz.config.StarterConfig;
import com.skydeps.autotacz.remote.GunpackRemoteSource;
import com.skydeps.autotacz.remote.HttpFetcher;
import com.skydeps.autotacz.remote.JsonManifestSource;
import com.skydeps.autotacz.remote.RemotePack;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 运行时共享常量与远程清单加载辅助。
 */
public final class ExportSupport {

    private ExportSupport() {
    }

    /**
     * 默认远程清单地址（jsDelivr CDN）。
     *
     * <p>与 {@link StarterConfig#DEFAULT_MANIFEST} 保持一致，避免 {@code raw.githubusercontent.com}
     * 在国内网络下不可达。格式见 {@link JsonManifestSource}。
     */
    public static final URI DEFAULT_MANIFEST = URI.create(StarterConfig.DEFAULT_MANIFEST);

    /**
     * 解析清单候选地址列表。
     *
     * <p>指定了自定义地址时只用该地址（失败不静默回退到官方源，避免掩盖自建源错误）；
     * 未指定时按「jsDelivr 主地址 → 备用地址」顺序尝试。
     */
    public static List<URI> resolveManifestUris(@Nullable String customManifest) {
        if (customManifest != null && !customManifest.isBlank()) {
            return List.of(URI.create(customManifest.trim()));
        }
        List<URI> uris = new ArrayList<>();
        uris.add(DEFAULT_MANIFEST);
        for (String fallback : StarterConfig.FALLBACK_MANIFESTS) {
            URI uri = URI.create(fallback);
            if (!uris.contains(uri)) {
                uris.add(uri);
            }
        }
        return List.copyOf(uris);
    }

    /**
     * 按主备顺序加载远程清单，返回可直接查询的 {@link GunpackRemoteSource}。
     *
     * <p>所有候选地址都失败时抛出最后一次 {@link IOException}。
     */
    public static GunpackRemoteSource loadManifestSource(@Nullable String customManifest,
                                                         HttpFetcher fetcher) throws IOException {
        List<URI> uris = resolveManifestUris(customManifest);
        IOException lastError = null;
        for (URI uri : uris) {
            try {
                List<RemotePack> packs = new JsonManifestSource("manifest", uri, fetcher).load();
                return new LoadedManifestSource(packs);
            } catch (IOException e) {
                lastError = e;
            }
        }
        throw lastError != null ? lastError : new IOException("没有可用的远程清单地址");
    }

    /** 已加载到内存的清单快照，避免一次命令里重复发 HTTP 请求。 */
    private record LoadedManifestSource(List<RemotePack> packs) implements GunpackRemoteSource {

        @Override
        public String name() {
            return "manifest";
        }

        @Override
        public List<RemotePack> search(String keyword) {
            String needle = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
            if (needle.isEmpty()) {
                return packs;
            }
            return packs.stream()
                    .filter(p -> p.namespace().toLowerCase(Locale.ROOT).contains(needle)
                            || p.displayName().toLowerCase(Locale.ROOT).contains(needle))
                    .toList();
        }

        @Override
        @Nullable
        public RemotePack findByNamespace(String namespace) {
            if (namespace == null) {
                return null;
            }
            String target = namespace.toLowerCase(Locale.ROOT);
            for (RemotePack pack : packs) {
                if (pack.namespace().toLowerCase(Locale.ROOT).equals(target)) {
                    return pack;
                }
            }
            return null;
        }
    }
}