package com.tnelection.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

/**
 * Fetches Tamil Nadu election results from ECI website.
 *
 * Uses Android WebView (real browser engine) to load pages so that:
 *  - Akamai CDN bot-protection is bypassed (WebView sends real browser TLS/fingerprint)
 *  - JavaScript-rendered table content is available
 *
 * Party overview  : https://results.eci.gov.in/ResultAcGenMay2026/partywiseresult-S22.htm
 * Constituency    : https://results.eci.gov.in/ResultAcGenMay2026/ConstituencywiseS22{N}.htm
 */
public class ElectionDataFetcher {

    private static final String TAG = "ElectionDataFetcher";

    private static final String TN_RESULTS_URL =
            "https://results.eci.gov.in/ResultAcGenMay2026/partywiseresult-S22.htm";

    // Full party name → known abbreviation (constituency pages omit the " - SHORT" suffix)
    private static final java.util.Map<String, String> FULL_NAME_TO_SHORT =
            new java.util.HashMap<String, String>() {{
        put("All India Anna Dravida Munnetra Kazhagam", "ADMK");
        put("Dravida Munnetra Kazhagam",                "DMK");
        put("Tamilaga Vettri Kazhagam",                 "TVK");
        put("Naam Tamilar Katchi",                      "NTK");
        put("Bharatiya Janata Party",                   "BJP");
        put("Indian National Congress",                 "INC");
        put("Pattali Makkal Katchi",                    "PMK");
        put("Desiya Murpokku Dravida Kazhagam",         "DMDK");
        put("Communist Party of India",                 "CPI");
        put("Communist Party of India  (Marxist)",      "CPM");
        put("Communist Party of India (Marxist)",       "CPM");
        put("Indian Union Muslim League",               "IUML");
        put("Viduthalai Chiruthaigal Katchi",           "VCK");
        put("Amma Makkal Munnettra Kazagam",            "AMMK");
        put("Marumalarchi Dravida Munnetra Kazhagam",   "MDMK");
        put("Puthiya Tamilagam",                        "PT");
        put("None of the Above",                        "NOTA");
    }};

    // Party color map (ARGB)
    private static final java.util.Map<String, Integer> PARTY_COLORS =
            new java.util.HashMap<String, Integer>() {{
        put("DMK",   0xFF_E52207);
        put("ADMK",  0xFF_00843D);
        put("TVK",   0xFF_0066CC);
        put("NTK",   0xFF_FF6600);
        put("BJP",   0xFF_FF9933);
        put("INC",   0xFF_19A84C);
        put("IUML",  0xFF_006400);
        put("VCK",   0xFF_8B0000);
        put("CPI",   0xFF_CC0000);
        put("CPM",   0xFF_AA0000);
        put("PMK",   0xFF_FF4500);
        put("DMDK",  0xFF_8B008B);
        put("AMMK",  0xFF_006400);
        put("MDMK",  0xFF_CC6600);
        put("NOTA",  0xFF_888888);
    }};

    private static final int DEFAULT_COLOR = 0xFF_9C27B0;

    private final Context appContext;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ElectionDataFetcher(Context context) {
        this.appContext = context.getApplicationContext();
    }

    // ── Callback interfaces ───────────────────────────────────────────────────

    public interface Callback {
        void onSuccess(List<PartyResult> results, int totalSeats, String lastUpdated);
        void onError(String error);
    }

    public interface ConstituencyCallback {
        void onSuccess(List<CandidateResult> topCandidates,
                       String constituencyName, String lastUpdated);
        void onError(String error);
    }

    // ── Internal WebView loader ───────────────────────────────────────────────

    private interface HtmlLoadCallback {
        void onSuccess(String html);
        void onError(String message);
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void loadUrl(final String url, final HtmlLoadCallback callback) {
        mainHandler.post(() -> {
            final WebView wv = new WebView(appContext);
            final WebSettings ws = wv.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setDomStorageEnabled(true);
            ws.setBlockNetworkImage(true);   // skip images — faster load
            ws.setCacheMode(WebSettings.LOAD_NO_CACHE);
            ws.setUserAgentString(
                "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/124.0.6367.82 Mobile Safari/537.36");

            final boolean[] done = {false};

            // Hard timeout: 20 seconds
            mainHandler.postDelayed(() -> {
                if (!done[0]) {
                    done[0] = true;
                    wv.stopLoading();
                    wv.destroy();
                    callback.onError("Timed out loading results. Check internet connection.");
                }
            }, 20_000);

            wv.addJavascriptInterface(new Object() {
                @JavascriptInterface
                public void onHtml(String html) {
                    if (done[0]) return;
                    done[0] = true;
                    mainHandler.post(wv::destroy);
                    // Parse on a background thread
                    new Thread(() -> callback.onSuccess(html != null ? html : "")).start();
                }
            }, "App");

            wv.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String pageUrl) {
                    // Wait 2 seconds after page load for dynamic JS tables to populate
                    mainHandler.postDelayed(() -> {
                        if (!done[0]) {
                            view.evaluateJavascript(
                                "App.onHtml(document.documentElement.outerHTML);", null);
                        }
                    }, 2000);
                }

                @Override
                public void onReceivedError(WebView view, int errorCode,
                                            String description, String failingUrl) {
                    if (!done[0]) {
                        done[0] = true;
                        mainHandler.post(wv::destroy);
                        callback.onError("Connection error: " + description);
                    }
                }
            });

            wv.loadUrl(url);
        });
    }

    // ── Public fetch methods ──────────────────────────────────────────────────

    public void fetchResults(final Callback callback) {
        loadUrl(TN_RESULTS_URL, new HtmlLoadCallback() {
            @Override
            public void onSuccess(String html) {
                List<PartyResult> results = parsePartyTable(html);
                if (results.isEmpty()) {
                    callback.onError("No results yet on ECI website.\n" +
                                     "Counting starts at 8:00 AM on May 4, 2026.");
                } else {
                    int total = 0;
                    for (PartyResult r : results) total += r.total;
                    String ts = java.text.DateFormat.getTimeInstance(
                            java.text.DateFormat.MEDIUM).format(new java.util.Date());
                    callback.onSuccess(results, total, ts);
                }
            }
            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void fetchConstituencyResults(final Constituency constituency,
                                         final ConstituencyCallback callback) {
        // ConstituencywiseS22{N}.htm has a clean 7-column table
        String url = "https://results.eci.gov.in/ResultAcGenMay2026/Constituencywise"
                + constituency.getEciCode() + ".htm";

        loadUrl(url, new HtmlLoadCallback() {
            @Override
            public void onSuccess(String html) {
                List<CandidateResult> candidates = parseCandidateTable(html);
                if (candidates.isEmpty()) {
                    callback.onError("No results yet for " + constituency.name + ".\n" +
                                     "Counting rounds not yet updated.");
                } else {
                    List<CandidateResult> top3 =
                            candidates.subList(0, Math.min(3, candidates.size()));
                    String ts = java.text.DateFormat.getTimeInstance(
                            java.text.DateFormat.MEDIUM).format(new java.util.Date());
                    callback.onSuccess(top3, constituency.name, ts);
                }
            }
            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    // ── Parsers ───────────────────────────────────────────────────────────────

    /**
     * Parse partywiseresult-S22.htm
     * Table columns: Party | Won | Leading | Total
     * (Some layouts have an image/flag in col[0] before the party name)
     */
    private List<PartyResult> parsePartyTable(String html) {
        List<PartyResult> results = new ArrayList<>();
        Document doc = Jsoup.parse(html);

        // Find the party data table
        Element dataTable = findTableWithPartyData(doc);
        if (dataTable == null) {
            Log.w(TAG, "parsePartyTable: no suitable table found");
            return results;
        }

        for (Element row : dataTable.select("tr")) {
            Elements cols = row.select("td");
            if (cols.size() < 3) continue;

            // Detect layout: try col[0] first, then col[1] (in case col[0] is an image)
            String rawPartyName;
            int wonIdx, leadingIdx;
            String c0 = cols.get(0).text().trim();
            if (c0.length() > 3 && !c0.matches("\\d+") && !c0.equalsIgnoreCase("Party")) {
                rawPartyName = c0;
                wonIdx = 1; leadingIdx = 2;
            } else if (cols.size() >= 4) {
                String c1 = cols.get(1).text().trim();
                if (c1.length() > 3 && !c1.matches("\\d+") && !c1.equalsIgnoreCase("Party")) {
                    rawPartyName = c1;
                    wonIdx = 2; leadingIdx = 3;
                } else {
                    continue;
                }
            } else {
                continue;
            }

            try {
                String shortName = extractShortName(rawPartyName);
                int dashIdx = rawPartyName.lastIndexOf(" - ");
                String cleanName = (dashIdx >= 0)
                        ? rawPartyName.substring(0, dashIdx).trim() : rawPartyName;
                int won     = parseIntSafe(cols.get(wonIdx).text());
                int leading = parseIntSafe(cols.get(leadingIdx).text());
                int color   = getPartyColor(shortName);
                results.add(new PartyResult(cleanName, shortName, won, leading, won + leading, color));
            } catch (Exception e) {
                Log.w(TAG, "Skipping party row: " + row.text(), e);
            }
        }

        results.sort((a, b) -> b.total - a.total);
        return results;
    }

    /** Find the HTML table that contains party result rows. */
    private Element findTableWithPartyData(Document doc) {
        for (Element table : doc.select("table")) {
            for (Element row : table.select("tr")) {
                Elements cols = row.select("td");
                if (cols.size() < 3) continue;
                // Check col[0] or col[1] for a recognisable party name
                for (int ci = 0; ci <= Math.min(1, cols.size() - 1); ci++) {
                    String txt = cols.get(ci).text().trim();
                    if (txt.length() > 5 && !txt.matches("[\\d\\s]+")
                            && !txt.equalsIgnoreCase("Party")
                            && txt.contains(" ")) {
                        return table;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Parse ConstituencywiseS22{N}.htm
     * Columns: SN | Candidate | Party | EVM Votes | Postal Votes | Total Votes | Vote%
     */
    private List<CandidateResult> parseCandidateTable(String html) {
        List<CandidateResult> list = new ArrayList<>();
        Document doc = Jsoup.parse(html);

        // Find table where col[0] is a serial number
        Element dataTable = null;
        outer:
        for (Element table : doc.select("table")) {
            for (Element row : table.select("tr")) {
                Elements cols = row.select("td");
                if (cols.size() >= 6 && cols.get(0).text().trim().matches("\\d+")) {
                    dataTable = table;
                    break outer;
                }
            }
        }
        if (dataTable == null) {
            Log.w(TAG, "parseCandidateTable: no suitable table found");
            return list;
        }

        for (Element row : dataTable.select("tr")) {
            Elements cols = row.select("td");
            if (cols.size() < 6) continue;
            if (!cols.get(0).text().trim().matches("\\d+")) continue;

            String candidateName = cols.get(1).text().trim();
            String partyName     = cols.get(2).text().trim();
            int votes            = parseIntSafe(cols.get(5).text()); // Total votes

            if (candidateName.isEmpty()) continue;
            if (partyName.equalsIgnoreCase("None of the Above")) continue;
            if (candidateName.equalsIgnoreCase("NOTA")) continue;

            String shortName = extractShortName(partyName);
            int color = getPartyColor(shortName);
            list.add(new CandidateResult(candidateName, partyName, shortName, votes, false, color));
        }

        list.sort((a, b) -> b.votes - a.votes);

        // Mark leader
        if (!list.isEmpty()) {
            CandidateResult leader = list.get(0);
            list.set(0, new CandidateResult(leader.name, leader.party, leader.partyShortName,
                    leader.votes, true, leader.partyColor));
        }

        return list;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String extractShortName(String fullName) {
        String trimmed = fullName.trim();
        // 1. Known full-name lookup
        for (java.util.Map.Entry<String, String> e : FULL_NAME_TO_SHORT.entrySet()) {
            if (e.getKey().equalsIgnoreCase(trimmed)) return e.getValue();
        }
        // 2. "Full Name - SHORT" suffix
        int dashIdx = trimmed.lastIndexOf(" - ");
        if (dashIdx >= 0) {
            String candidate = trimmed.substring(dashIdx + 3).trim();
            if (!candidate.isEmpty() && candidate.length() <= 15 && !candidate.contains(" "))
                return candidate;
        }
        // 3. Parentheses "Full Name (SHORT)"
        int ps = trimmed.indexOf('('), pe = trimmed.indexOf(')');
        if (ps >= 0 && pe > ps) return trimmed.substring(ps + 1, pe).trim();
        // 4. Initials fallback
        String[] words = trimmed.split("\\s+");
        if (words.length == 1)
            return trimmed.length() > 10 ? trimmed.substring(0, 6) : trimmed;
        StringBuilder sb = new StringBuilder();
        for (String w : words) if (!w.isEmpty()) sb.append(w.charAt(0));
        return sb.toString().toUpperCase();
    }

    private int getPartyColor(String shortName) {
        for (java.util.Map.Entry<String, Integer> e : PARTY_COLORS.entrySet())
            if (e.getKey().equalsIgnoreCase(shortName)) return e.getValue();
        return DEFAULT_COLOR;
    }

    private int parseIntSafe(String s) {
        if (s == null || s.isEmpty() || s.equals("-")) return 0;
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
