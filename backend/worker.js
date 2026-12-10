/**
 * TRUTHSCAN AI — Free-Tier Cloudflare Worker Secure API Gateway
 * Keeps all API secrets out of the Android APK, enforces rate limits,
 * caches public responses at the edge, and grounds Gemini strictly in retrieved evidence.
 */

const RATE_WINDOW_MS = 60_000;
const MAX_REQ_PER_MIN = 25;
const ipHits = new Map();

function checkRateLimit(ip) {
  const now = Date.now();
  const entry = ipHits.get(ip) || { count: 0, resetAt: now + RATE_WINDOW_MS };
  if (now > entry.resetAt) {
    entry.count = 1;
    entry.resetAt = now + RATE_WINDOW_MS;
  } else {
    entry.count += 1;
  }
  ipHits.set(ip, entry);
  return entry.count <= MAX_REQ_PER_MIN;
}

function jsonResponse(data, status = 200, cacheSeconds = 0) {
  const headers = {
    "Content-Type": "application/json; charset=utf-8",
    "X-Content-Type-Options": "nosniff",
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
  };
  if (cacheSeconds > 0) {
    headers["Cache-Control"] = `public, max-age=${cacheSeconds}`;
  }
  return new Response(JSON.stringify(data), { status, headers });
}

async function cachedJsonFetch(cacheKeyUrl, targetUrl, ttlSeconds = 300, extraHeaders = {}) {
  const cache = caches.default;
  const cacheReq = new Request(cacheKeyUrl, { method: "GET" });
  const hit = await cache.match(cacheReq);
  if (hit) return hit;

  const resp = await fetch(targetUrl, {
    headers: { "User-Agent": "TruthScanAI-Gateway/1.0", ...extraHeaders },
  });
  const text = await resp.text();
  if (!resp.ok) {
    return jsonResponse({ error: `Upstream HTTP ${resp.status}`, upstreamStatus: resp.status }, resp.status);
  }
  const out = new Response(text, {
    status: 200,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": `public, max-age=${ttlSeconds}`,
      "Access-Control-Allow-Origin": "*",
    },
  });
  await cache.put(cacheReq, out.clone());
  return out;
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, {
        headers: {
          "Access-Control-Allow-Origin": "*",
          "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
          "Access-Control-Allow-Headers": "Content-Type",
        },
      });
    }

    const clientIp = request.headers.get("CF-Connecting-IP") || "unknown";
    if (!checkRateLimit(clientIp)) {
      return jsonResponse({ error: "Rate limit exceeded. Please wait 60 seconds." }, 429);
    }

    const url = new URL(request.url);
    const path = url.pathname;
    const q = (url.searchParams.get("q") || "").trim().slice(0, 240);

    try {
      if (path === "/health") {
        return jsonResponse({
          status: "ok",
          configured: {
            gemini: Boolean(env.GEMINI_API_KEY),
            googleFactCheck: Boolean(env.GOOGLE_FACT_CHECK_KEY),
            currents: Boolean(env.CURRENTS_API_KEY),
            newsdata: Boolean(env.NEWSDATA_API_KEY),
            guardian: Boolean(env.GUARDIAN_API_KEY),
          },
        }, 200, 60);
      }

      if (path === "/api/factcheck") {
        if (!env.GOOGLE_FACT_CHECK_KEY) return jsonResponse({ error: "GOOGLE_FACT_CHECK_KEY not configured" }, 503);
        if (!q) return jsonResponse({ error: "Missing q parameter" }, 400);
        const target = `https://factchecktools.googleapis.com/v1alpha1/claims:search?query=${encodeURIComponent(q)}&pageSize=10&key=${encodeURIComponent(env.GOOGLE_FACT_CHECK_KEY)}`;
        return cachedJsonFetch(`https://cache.truthscan.local/fc?q=${encodeURIComponent(q)}`, target, 600);
      }

      if (path === "/api/currents") {
        if (!env.CURRENTS_API_KEY) return jsonResponse({ error: "CURRENTS_API_KEY not configured" }, 503);
        if (!q) return jsonResponse({ error: "Missing q parameter" }, 400);
        const target = `https://api.currentsapi.services/v1/search?keywords=${encodeURIComponent(q)}&language=en&apiKey=${encodeURIComponent(env.CURRENTS_API_KEY)}`;
        return cachedJsonFetch(`https://cache.truthscan.local/currents?q=${encodeURIComponent(q)}`, target, 600);
      }

      if (path === "/api/newsdata") {
        if (!env.NEWSDATA_API_KEY) return jsonResponse({ error: "NEWSDATA_API_KEY not configured" }, 503);
        if (!q) return jsonResponse({ error: "Missing q parameter" }, 400);
        const country = url.searchParams.get("country") || "";
        const countryParam = country ? `&country=${encodeURIComponent(country)}` : "";
        const target = `https://newsdata.io/api/1/latest?q=${encodeURIComponent(q)}&language=en${countryParam}&apikey=${encodeURIComponent(env.NEWSDATA_API_KEY)}`;
        return cachedJsonFetch(`https://cache.truthscan.local/newsdata?q=${encodeURIComponent(q)}&c=${country}`, target, 600);
      }

      if (path === "/api/guardian") {
        const key = env.GUARDIAN_API_KEY || "test";
        if (!q) return jsonResponse({ error: "Missing q parameter" }, 400);
        const target = `https://content.guardianapis.com/search?q=${encodeURIComponent(q)}&page-size=8&show-fields=trailText,headline&api-key=${encodeURIComponent(key)}`;
        return cachedJsonFetch(`https://cache.truthscan.local/guardian?q=${encodeURIComponent(q)}`, target, 600);
      }

      if (path === "/api/analyze" && request.method === "POST") {
        if (!env.GEMINI_API_KEY) return jsonResponse({ error: "GEMINI_API_KEY not configured" }, 503);
        const body = await request.json();
        const claim = String(body.claim || "").slice(0, 1500);
        const evidence = Array.isArray(body.evidence) ? body.evidence.slice(0, 20) : [];
        if (!claim) return jsonResponse({ error: "Missing claim" }, 400);

        const systemInstruction = [
          "You are TruthScan AI, an impartial fact-verification analyst.",
          "CRITICAL RULES:",
          "1. Base conclusions STRICTLY on the provided EVIDENCE items. Never fabricate citations, dates, URLs, or facts.",
          "2. Never assume missing search results mean a claim is FALSE. If evidence is absent or insufficient, output UNVERIFIED or DEVELOPING.",
          "3. Output ONLY valid JSON matching this exact schema:",
          '{"verdict":"VERIFIED|MOSTLY_TRUE|MISLEADING|PARTLY_FALSE|FALSE|UNVERIFIED|DEVELOPING","confidence":0,"explanation":"","misleadingContext":"","supportingUrls":[],"contradictingUrls":[]}',
          "4. Every URL in supportingUrls and contradictingUrls MUST appear verbatim in the provided EVIDENCE."
        ].join("\n");

        const geminiUrl = `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(env.GEMINI_API_KEY)}`;
        const geminiResp = await fetch(geminiUrl, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            systemInstruction: { parts: [{ text: systemInstruction }] },
            contents: [{
              role: "user",
              parts: [{ text: JSON.stringify({ claim, evidence }) }]
            }],
            generationConfig: {
              temperature: 0.1,
              responseMimeType: "application/json"
            }
          }),
        });

        const raw = await geminiResp.json();
        if (!geminiResp.ok) {
          return jsonResponse({ error: raw?.error?.message || `Gemini HTTP ${geminiResp.status}` }, geminiResp.status);
        }
        const text = raw?.candidates?.[0]?.content?.parts?.[0]?.text || "{}";
        return jsonResponse({ analysis: JSON.parse(text), model: "gemini-2.5-flash" }, 200, 0);
      }

      return jsonResponse({ error: "Endpoint not found" }, 404);
    } catch (err) {
      return jsonResponse({ error: String(err?.message || err) }, 500);
    }
  }
};
