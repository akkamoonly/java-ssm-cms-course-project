
package edu.course.lab.cms.content.web;

import edu.course.lab.cms.content.model.ArticleStatus;
import edu.course.lab.cms.platform.api.PageQuery;

public class AdminArticleQuery extends PageQuery {
    private ArticleStatus status;

    public ArticleStatus getStatus() {
        return status;
    }

    public void setStatus(ArticleStatus status) {
        this.status = status;
    }
}
