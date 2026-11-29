
package edu.course.lab.cms.content.support;

import edu.course.lab.cms.platform.api.ApiException;
import org.springframework.http.HttpStatus;

public final class ContentExceptions {
    private ContentExceptions() {
    }

    public static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ARTICLE_NOT_FOUND", "文章不存在");
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "ARTICLE_STATUS_CONFLICT", message);
    }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }
}
