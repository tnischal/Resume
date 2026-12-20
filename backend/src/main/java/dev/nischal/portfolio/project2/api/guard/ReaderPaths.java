package dev.nischal.portfolio.project2.api.guard;

/** Which URLs belong to Project 2 (the reader pages and its API). */
public final class ReaderPaths {

    public static final String PAGES = "/projects/tartam-sagar/reader";
    public static final String API = "/api/p2/";

    private ReaderPaths() {
    }

    static boolean isReader(String uri) {
        return uri.startsWith(API) || uri.equals(PAGES) || uri.startsWith(PAGES + "/") || uri.equals("/reader.html");
    }
}
