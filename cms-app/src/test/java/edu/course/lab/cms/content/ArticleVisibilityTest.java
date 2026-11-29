
package edu.course.lab.cms.content;

import edu.course.lab.cms.content.model.Article;
import edu.course.lab.cms.content.model.ArticleStatus;
import edu.course.lab.cms.content.model.VisibilityScope;
import edu.course.lab.cms.content.service.ArticleQueryService;
import edu.course.lab.cms.content.spi.CategoryView;
import edu.course.lab.cms.content.web.ArticleSearchQuery;
import edu.course.lab.cms.platform.api.ApiException;
import edu.course.lab.cms.platform.session.CurrentUser;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArticleVisibilityTest {
    private final LinkedHashMap<Long, Article> store = new LinkedHashMap<>();
    private ArticleQueryService queries;
    private final CurrentUser mechReader = new CurrentUser(4L, 1L, Set.of());
    private final CurrentUser otherReader = new CurrentUser(5L, 2L, Set.of());
    private long bulletinId;
    private long openId;
    private long offlinedId;

    @BeforeEach
    void setUp() {
        var catalog = InMemoryContentSupport.catalog(
                new CategoryView(3, 0, "安全通报", 30, true),
                new CategoryView(105, 3, "化学类通报", 10, true),
                new CategoryView(106, 3, "机电类通报", 20, true),
                new CategoryView(107, 3, "停用通报", 30, false));
        queries = new ArticleQueryService(InMemoryContentSupport.articles(store), catalog);

        bulletinId = put(published(11, "机电类设备防护通报", 106, VisibilityScope.LAB_TYPE, 1L,
                LocalDateTime.of(2026, 11, 20, 8, 0)));
        openId = put(published(12, "全校实验室防火须知", 105, VisibilityScope.ALL, null,
                LocalDateTime.of(2026, 11, 21, 8, 0)));
        offlinedId = put(published(13, "已下架通报", 106, VisibilityScope.ALL, null,
                LocalDateTime.of(2026, 11, 19, 8, 0)));
        store.get(offlinedId).setStatus(ArticleStatus.OFFLINE);
        put(published(14, "停用分类下的通报", 107, VisibilityScope.ALL, null,
                LocalDateTime.of(2026, 11, 22, 8, 0)));
    }

    @Test
    void electromechanicalBulletinIsHiddenFromOtherLabInListSearchAndDetail() {
        ArticleSearchQuery all = new ArticleSearchQuery();
        var mechList = queries.listVisible(mechReader, all);
        var otherList = queries.listVisible(otherReader, all);
        assertTrue(mechList.items().stream().anyMatch(item -> item.id() == bulletinId));
        assertTrue(otherList.items().stream().noneMatch(item -> item.id() == bulletinId));
        assertTrue(otherList.items().stream().anyMatch(item -> item.id() == openId));

        ArticleSearchQuery search = new ArticleSearchQuery();
        search.setKeyword("防护");
        assertEquals(1, queries.listVisible(mechReader, search).total());
        assertEquals(0, queries.listVisible(otherReader, search).total());

        assertEquals("机电类设备防护通报", queries.getVisible(mechReader, bulletinId).title());
        var hidden = assertThrows(ApiException.class, () -> queries.getVisible(otherReader, bulletinId));
        assertEquals(404, hidden.status().value());
        assertEquals("ARTICLE_NOT_FOUND", hidden.code());
    }

    @Test
    void offlinedArticleDisappearsFromListSearchAndDetail() {
        ArticleSearchQuery query = new ArticleSearchQuery();
        query.setKeyword("下架");
        assertEquals(0, queries.listVisible(mechReader, query).total());
        assertTrue(queries.listVisible(mechReader, new ArticleSearchQuery()).items()
                .stream().noneMatch(item -> item.id() == offlinedId));
        var missing = assertThrows(ApiException.class, () -> queries.getVisible(mechReader, offlinedId));
        assertEquals(404, missing.status().value());
    }

    @Test
    void keywordCategoryAndTimeFiltersShareVisibilityRules() {
        ArticleSearchQuery byCategory = new ArticleSearchQuery();
        byCategory.setCategoryId(3L);
        assertEquals(2, queries.listVisible(mechReader, byCategory).total());
        assertEquals(1, queries.listVisible(otherReader, byCategory).total());

        ArticleSearchQuery byTime = new ArticleSearchQuery();
        byTime.setFrom(LocalDateTime.of(2026, 11, 21, 0, 0));
        byTime.setTo(LocalDateTime.of(2026, 11, 22, 0, 0));
        assertEquals(1, queries.listVisible(mechReader, byTime).total());
        assertEquals(openId, queries.listVisible(mechReader, byTime).items().get(0).id());

        ArticleSearchQuery paged = new ArticleSearchQuery();
        paged.setPage(1);
        paged.setSize(1);
        var page = queries.listVisible(mechReader, paged);
        assertEquals(2, page.total());
        assertEquals(1, page.items().size());
        assertEquals(openId, page.items().get(0).id());
    }

    private long put(Article article) {
        store.put(article.getId(), article);
        return article.getId();
    }

    private static Article published(long id, String title, long categoryId, VisibilityScope visibility,
            Long labTypeId, LocalDateTime publishedAt) {
        Article article = new Article();
        article.setId(id);
        article.setTitle(title);
        article.setBody(title + "正文");
        article.setAuthorId(2L);
        article.setCategoryId(categoryId);
        article.setVisibility(visibility);
        article.setTargetLabTypeId(labTypeId);
        article.setStatus(ArticleStatus.PUBLISHED);
        article.setPublishedAt(publishedAt);
        article.setDeleted(0);
        return article;
    }
}
