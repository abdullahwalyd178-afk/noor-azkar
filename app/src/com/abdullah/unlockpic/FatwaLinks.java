package com.abdullah.unlockpic;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * Links to the fatwa search of official, established sites. The app only opens the site with the
 * question already in its own search box; the answer comes from that site and is never generated,
 * summarised or edited here.
 *
 * Both formats were taken from the sites themselves, not guessed:
 *  - Dar al-Ifta al-Misriyyah: the address its own "بحث" link uses on the search page.
 *  - Islamweb: the address its fatwa search box produces.
 */
public final class FatwaLinks {
  private FatwaLinks() {}

  /** Egypt's Dar al-Ifta: the official search page, with the question already typed in. */
  static final String DAR_ALIFTA = "https://www.dar-alifta.org/ar/home/search?searchQuery=";
  /** Islamweb: its fatwa-only web search. */
  static final String ISLAMWEB = "https://www.islamweb.net/ar/fatwa/?page=websearch&stxt=";

  static final String DAR_ALIFTA_HOME = "https://www.dar-alifta.org/ar/fatwaresearch";
  static final String ISLAMWEB_HOME = "https://www.islamweb.net/ar/fatwa/";

  static String darAlifta(String question) { return url(DAR_ALIFTA, DAR_ALIFTA_HOME, question); }

  static String islamweb(String question) { return url(ISLAMWEB, ISLAMWEB_HOME, question); }

  /** The site's search with the question encoded into it, or the site's own search page when empty. */
  static String url(String base, String home, String question) {
    String q = question == null ? "" : question.trim();
    if (q.length() == 0) return home;
    try {
      return base + URLEncoder.encode(q, "UTF-8");
    } catch (UnsupportedEncodingException e) {
      return home;
    }
  }
}

