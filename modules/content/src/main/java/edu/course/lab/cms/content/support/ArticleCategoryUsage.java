
package edu.course.lab.cms.content.support;

import edu.course.lab.cms.content.mapper.ArticleMapper;
import org.springframework.stereotype.Component;

/**
 * 统计分类下所有文章引用数（含已逻辑删除的历史文章，与数据库外键 fk_article_category 保持一致），
 * 供模块 B 删除分类前检查引用。
 */
@Component
public class ArticleCategoryUsage {
    private final ArticleMapper articles;

    public ArticleCategoryUsage(ArticleMapper articles) {
        this.articles = articles;
    }

    public long countByCategoryId(long categoryId) {
        return articles.countAllByCategoryId(categoryId);
    }
}
