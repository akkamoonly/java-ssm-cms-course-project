package edu.course.lab.cms.content.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.course.lab.cms.content.ContentPermissions;
import edu.course.lab.cms.content.mapper.ArticleMapper;
import edu.course.lab.cms.content.model.Article;
import edu.course.lab.cms.content.model.ArticleStatus;
import edu.course.lab.cms.content.model.VisibilityScope;
import edu.course.lab.cms.content.spi.CategoryCatalog;
import edu.course.lab.cms.content.support.ContentExceptions;
import edu.course.lab.cms.content.web.AdminArticleQuery;
import edu.course.lab.cms.content.web.ArticleSearchQuery;
import edu.course.lab.cms.content.web.ArticleView;
import edu.course.lab.cms.platform.api.PageResult;
import edu.course.lab.cms.platform.session.CurrentUser;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArticleQueryService {
    private final ArticleMapper articles;
    private final CategoryCatalog categories;

    public ArticleQueryService(ArticleMapper articles, CategoryCatalog categories) {
        this.articles = articles;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public PageResult<ArticleView> listVisible(CurrentUser user, ArticleSearchQuery query) {
        if (query.getFrom() != null && query.getTo() != null && !query.getFrom().isBefore(query.getTo())) {
            throw ContentExceptions.badRequest("INVALID_TIME_RANGE", "开始时间必须早于结束时间");
        }
        List<Long> categoryIds = visibleCategoryIds(query.getCategoryId());
        if (categoryIds.isEmpty()) {
            return new PageResult<>(List.of(), query.getPage(), query.getSize(), 0);
        }
        var page = new Page<Article>(query.getPage(), query.getSize());
        List<Article> items = articles.searchVisible(
                page, user.labTypeId(), categoryIds, keywordLike(query.getKeyword()), query.getFrom(), query.getTo());
        return new PageResult<>(items.stream().map(ArticleView::from).toList(),
                page.getCurrent(), page.getSize(), page.getTotal());
    }

    @Transactional(readOnly = true)
    public ArticleView getVisible(CurrentUser user, long articleId) {
        Article article = articles.selectById(articleId);
        if (!isVisibleTo(user, article)) {
            throw ContentExceptions.notFound();
        }
        return ArticleView.from(article);
    }

    @Transactional(readOnly = true)
    public PageResult<ArticleView> listAdmin(CurrentUser user, AdminArticleQuery query) {
        var wrapper = new LambdaQueryWrapper<Article>()
                .orderByDesc(Article::getUpdatedAt)
                .orderByDesc(Article::getId);
        if (query.getStatus() != null) {
            wrapper.eq(Article::getStatus, query.getStatus());
        }
        if (!canManageAll(user)) {
            wrapper.eq(Article::getAuthorId, user.userId());
        }
        var page = articles.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return new PageResult<>(page.getRecords().stream().map(ArticleView::from).toList(),
                page.getCurrent(), page.getSize(), page.getTotal());
    }

    @Transactional(readOnly = true)
    public ArticleView getAdmin(CurrentUser user, long articleId) {
        Article article = articles.selectById(articleId);
        if (article == null) {
            throw ContentExceptions.notFound();
        }
        if (!canManageAll(user) && article.getAuthorId() != user.userId()) {
            throw ContentExceptions.notFound();
        }
        return ArticleView.from(article);
    }

    private List<Long> visibleCategoryIds(Long categoryId) {
        return categories.effectiveCategoryIds(categoryId == null ? 0L : categoryId);
    }

    private boolean isVisibleTo(CurrentUser user, Article article) {
        if (article == null || article.getStatus() != ArticleStatus.PUBLISHED) {
            return false;
        }
        if (!categories.isPublishable(article.getCategoryId())) {
            return false;
        }
        if (article.getVisibility() == VisibilityScope.ALL) {
            return true;
        }
        return article.getVisibility() == VisibilityScope.LAB_TYPE
                && user.labTypeId() != null
                && user.labTypeId().equals(article.getTargetLabTypeId());
    }

    private static boolean canManageAll(CurrentUser user) {
        return user.permissions().contains(ContentPermissions.ARTICLE_REVIEW)
                || user.permissions().contains(ContentPermissions.ARTICLE_PUBLISH);
    }

    static String keywordLike(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return "%" + escapeLike(keyword.strip()) + "%";
    }

    private static String escapeLike(String keyword) {
        return keyword.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
