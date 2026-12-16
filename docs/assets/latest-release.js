(function () {
  var STATIC_LATEST_APK =
    "https://github.com/adityasing9/BMSIT-CP/releases/download/latest/BMSIT-CP.apk";
  var VERSION_JSON_URL =
    "https://raw.githubusercontent.com/adityasing9/BMSIT-CP/main/version.json";
  var GITHUB_RELEASE_API_URL =
    "https://api.github.com/repos/adityasing9/BMSIT-CP/releases/tags/latest";

  function sanitizeReleaseUrl(candidate) {
    if (typeof candidate !== "string") return "";
    var trimmed = candidate.trim();
    if (
      trimmed.indexOf("https://github.com/adityasing9/BMSIT-CP/releases/") === 0
    ) {
      return trimmed;
    }
    return "";
  }

  function runWhenDomReady(fn) {
    if (document.readyState === "loading") {
      document.addEventListener("DOMContentLoaded", fn, { once: true });
    } else {
      fn();
    }
  }

  function applyLatestMetadata(meta) {
    if (!meta || !meta.versionName) return;
    var versionTag =
      meta.versionName.charAt(0) === "v"
        ? meta.versionName
        : "v" + meta.versionName;
    var apkUrl = sanitizeReleaseUrl(meta.downloadUrl) || STATIC_LATEST_APK;
    var apkName = apkUrl.split("/").pop() || "BMSIT-CP.apk";

    window.__BMSIT_LATEST_RELEASE__ = {
      versionTag: versionTag,
      apkUrl: apkUrl,
      apkName: apkName
    };

    runWhenDomReady(function () {
      var linkNodes = document.querySelectorAll("[data-latest-apk-href]");
      for (var i = 0; i < linkNodes.length; i++) {
        var node = linkNodes[i];
        if (node.tagName === "META") {
          node.setAttribute("content", "2;url=" + apkUrl);
        } else {
          node.setAttribute("href", apkUrl);
        }
      }

      var textNodes = document.querySelectorAll("[data-version-template]");
      for (var j = 0; j < textNodes.length; j++) {
        var el = textNodes[j];
        var tpl = el.getAttribute("data-version-template") || "{version}";
        el.textContent = tpl
          .replace(/\{version\}/g, versionTag)
          .replace(/\{apk\}/g, apkName);
      }

      try {
        document.dispatchEvent(
          new CustomEvent("bmsit:latest-release", {
            detail: window.__BMSIT_LATEST_RELEASE__
          })
        );
      } catch (_) {}
    });
  }

  function fetchFromVersionJson() {
    return fetch(VERSION_JSON_URL + "?_t=" + Math.floor(Date.now() / 60000))
      .then(function (resp) {
        if (!resp.ok) throw new Error("version.json HTTP " + resp.status);
        return resp.json();
      })
      .then(function (data) {
        if (!data || !data.versionName) throw new Error("Missing versionName");
        return {
          versionName: String(data.versionName),
          downloadUrl: data.downloadUrl || ""
        };
      });
  }

  function fetchFromReleaseApi() {
    return fetch(GITHUB_RELEASE_API_URL)
      .then(function (resp) {
        if (!resp.ok) throw new Error("GitHub API HTTP " + resp.status);
        return resp.json();
      })
      .then(function (rel) {
        var nameMatch =
          rel && rel.name ? String(rel.name).match(/v?\d+\.\d+\.\d+/) : null;
        var assets = (rel && Array.isArray(rel.assets) && rel.assets) || [];
        var versionedAsset = null;
        var fallbackAsset = null;
        for (var i = 0; i < assets.length; i++) {
          var a = assets[i];
          if (!a || !a.name || !a.browser_download_url) continue;
          if (/^BMSIT-CP-v.*\.apk$/i.test(a.name)) {
            versionedAsset = a;
            break;
          }
          if (/\.apk$/i.test(a.name)) {
            fallbackAsset = fallbackAsset || a;
          }
        }
        var chosen = versionedAsset || fallbackAsset;
        var assetVersionMatch =
          chosen && chosen.name
            ? chosen.name.match(/v(\d+\.\d+\.\d+)/i)
            : null;
        var versionName =
          (assetVersionMatch && assetVersionMatch[1]) ||
          (nameMatch && nameMatch[0].replace(/^v/i, "")) ||
          "";
        return {
          versionName: versionName,
          downloadUrl: chosen ? chosen.browser_download_url : STATIC_LATEST_APK
        };
      });
  }

  var resolved = fetchFromVersionJson().catch(fetchFromReleaseApi);
  window.__BMSIT_LATEST_PROMISE__ = resolved.then(
    function (meta) {
      applyLatestMetadata(meta);
      return window.__BMSIT_LATEST_RELEASE__ || {
        versionTag: "Latest",
        apkUrl: STATIC_LATEST_APK,
        apkName: "BMSIT-CP.apk"
      };
    },
    function () {
      return {
        versionTag: "Latest",
        apkUrl: STATIC_LATEST_APK,
        apkName: "BMSIT-CP.apk"
      };
    }
  );
})();
