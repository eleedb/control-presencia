package software.ulpgc.infrastructure.web;

/** Response of the web form: HTTP status code and HTML page. */
record Page(int status, String html) {
}
