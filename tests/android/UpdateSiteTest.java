// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

public class UpdateSiteTest {
    public static void main(String[] args) {
        // The tag in the address a redirect gives.
        String page = "https://github.com/ryanpy9090/Ridroid/releases/tag/";
        if (!"v0.9".equals(UpdateSite.tagOf(page + "v0.9"))) throw new AssertionError();
        if (!"v0.9".equals(UpdateSite.tagOf(page + "v0.9?foo=bar#x"))) throw new AssertionError();
        if (!"v0.9".equals(UpdateSite.tagOf("/ryanpy9090/Ridroid/releases/tag/v0.9"))) throw new AssertionError();
        if (!"v0.10".equals(UpdateSite.tagOf(page + "v0.10/"))) throw new AssertionError();
        for (String none : new String[] {null, "", "https://github.com/ryanpy9090/Ridroid/releases", page,
                "https://github.com/other/Ridroid/releases/tag/v0.9",
                "https://github.com/tiann/iDroid/releases/tag/v0.9",
                "https://github.com/ryanpy9090/Ridroid/releases/latest"})
            if (UpdateSite.tagOf(none) != null) throw new AssertionError(none);

        // A redirect must name this release page, not merely contain its address.
        String[] valid = {page + "a/b", page + "a/b/#notes?x=1", page + "v0.9#notes?x=1",
                page + "ridroid-beta-0.12.0-87-g4ea48d7c",
                "https://GITHUB.COM/ryanpy9090/Ridroid/releases/tag/v0.9",
                "https://github.com:443/ryanpy9090/Ridroid/releases/tag/v0.9"};
        String[] tags = {"a/b", "a/b", "v0.9", "ridroid-beta-0.12.0-87-g4ea48d7c", "v0.9", "v0.9"};
        for (int i = 0; i < valid.length; i++)
            if (!tags[i].equals(UpdateSite.tagOf(valid[i]))) throw new AssertionError(valid[i]);
        for (String none : new String[] {
                "https://example.invalid/?next=" + page + "v0.9",
                "https://example.invalid/#" + page + "v0.9",
                "https://github.com/other/repo?next=" + page + "v0.9",
                "//example.invalid/" + page + "v0.9",
                "//github.com/ryanpy9090/Ridroid/releases/tag/v0.9",
                "///ryanpy9090/Ridroid/releases/tag/v0.9",
                "http://github.com/ryanpy9090/Ridroid/releases/tag/v0.9",
                "https://user@github.com/ryanpy9090/Ridroid/releases/tag/v0.9",
                "https://github.com:8443/ryanpy9090/Ridroid/releases/tag/v0.9",
                "https://github.com.example.invalid/ryanpy9090/Ridroid/releases/tag/v0.9",
                "https://g\u0131thub.com/ryanpy9090/Ridroid/releases/tag/v0.9",
                "https://g\u0130thub.com:443/ryanpy9090/Ridroid/releases/tag/v0.9",
                page + "v 0.9", page + "v0.9%", page + "../v0.9",
                page + "%2e%2e/v0.9", page + "a//b", page + "%2f", page + "/"})
            if (UpdateSite.tagOf(none) != null) throw new AssertionError(none);

        // Versions as the API's tags and release names gave them: upstream's "v0.9" is
        // "0.9", and this fork's release tag is the build's VERSION_NAME without the
        // workflow's prefix (scripts/build-apk.sh).
        if (!"0.9".equals(UpdateSite.versionOfTag("v0.9")) || !"0.10".equals(UpdateSite.versionOfTag("V0.10"))
                || !"0.9".equals(UpdateSite.versionOfTag("0.9")) || UpdateSite.versionOfTag(null) != null)
            throw new AssertionError();
        if (!"0.12.0-87-g4ea48d7c".equals(UpdateSite.versionOfTag("ridroid-beta-0.12.0-87-g4ea48d7c"))
                || !"0.12.0-89-g648bf35b".equals(UpdateSite.versionOfTag("ridroid-beta-0.12.0-89-g648bf35b")))
            throw new AssertionError();
        if (!"0.9-86-gb8ea481".equals(UpdateSite.versionOfTitle("iDroid beta 0.9-86-gb8ea481"))
                || !"1.0".equals(UpdateSite.versionOfTitle("iDroid beta v1.0"))
                || !"".equals(UpdateSite.versionOfTitle(null)) || !"".equals(UpdateSite.versionOfTitle("  ")))
            throw new AssertionError();

        // Addresses by the workflow's naming, each an APK that can be asked for.
        String site = "https://github.com/ryanpy9090/Ridroid/releases/";
        if (!UpdateSite.asset("v0.9").equals(site + "download/v0.9/iDroid-v0.9.apk"))
            throw new AssertionError(UpdateSite.asset("v0.9"));
        if (!UpdateSite.asset("ridroid-beta-0.12.0-87-g4ea48d7c")
                .equals(site + "download/ridroid-beta-0.12.0-87-g4ea48d7c/iDroid-ridroid-beta-0.12.0-87-g4ea48d7c.apk"))
            throw new AssertionError(UpdateSite.asset("ridroid-beta-0.12.0-87-g4ea48d7c"));
        if (!UpdateSite.asset(UpdateSite.BETA_TAG).equals(site + "download/beta/iDroid-beta.apk"))
            throw new AssertionError(UpdateSite.asset(UpdateSite.BETA_TAG));
        if (!UpdateSite.asset("a/b").equals(site + "download/a/b/iDroid-a-b.apk")) throw new AssertionError();
        if (!UpdateSite.page("v0.9").equals(page + "v0.9") || !UpdateSite.isPage(page + "v0.9", "v0.9")
                || UpdateSite.isPage(page + "v0.9", "v0.8") || UpdateSite.isPage(null, "v0.9"))
            throw new AssertionError();
        if (!UpdateSite.latest().equals(site + "latest") || !UpdateSite.feed().equals("https://github.com/ryanpy9090/Ridroid/releases.atom"))
            throw new AssertionError();
        System.out.println("UpdateSite OK");
    }
}
