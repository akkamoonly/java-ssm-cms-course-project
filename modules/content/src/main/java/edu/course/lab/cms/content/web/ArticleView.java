
package edu.course.lab.cms.content.web;

import edu.course.lab.cms.content.model.Article;
import edu.course.lab.cms.content.model.ArticleStatus;
import edu.course.lab.cms.content.model.VisibilityScope;
import java.time.LocalDateTime;

public record ArticleView(
        long id,
        String title,
        String body,
        long authorId,
        long categoryId,
        VisibilityScope visibility,
        Long targetLabTypeId,
        ArticleStatus status,
        LocalDateTime publishedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ArticleView from(Article article) {
        return new ArticleView(
                article.getId(),
                article.getTitle(),
                article.getBody(),
                article.getAuthorId(),
                article.getCategoryId(),
                article.getVisibility(),
                article.getTargetLabTypeId(),
                article.getStatus(),
                article.getPublishedAt(),
                article.getCreatedAt(),
                article.getUpdatedAt());
    }
}
