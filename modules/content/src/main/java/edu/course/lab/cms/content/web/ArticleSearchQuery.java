
package edu.course.lab.cms.content.web;

import edu.course.lab.cms.platform.api.PageQuery;
import java.time.LocalDateTime;

public class ArticleSearchQuery extends PageQuery {
    private String keyword;
    private Long categoryId;
    private LocalDateTime from;
    private LocalDateTime to;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public LocalDateTime getFrom() {
        return from;
    }

    public void setFrom(LocalDateTime from) {
        this.from = from;
    }

    public LocalDateTime getTo() {
        return to;
    }

    public void setTo(LocalDateTime to) {
        this.to = to;
    }
}
