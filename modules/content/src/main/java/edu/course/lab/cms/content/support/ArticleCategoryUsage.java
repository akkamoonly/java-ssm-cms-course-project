
package edu.course.lab.cms.content.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.course.lab.cms.content.mapper.ArticleMapper;
import edu.course.lab.cms.content.model.Article;
import org.springframework.stereotype.Component;

/**
 * 统计分类下未删除文章数，供 B 删除分类前检查引用。
 * 合入 B 后可由适配器注册为 CategoryArticleReference，不要在本包复制同名接口。
 */
@Component
public class ArticleCategoryUsage {
    private final ArticleMapper articles;

    public ArticleCategoryUsage(ArticleMapper articles) {
        this.articles = articles;
    }

    public long countByCategoryId(long categoryId) {
        return articles.selectCount(new LambdaQueryWrapper<Article>().eq(Article::getCategoryId, categoryId));
    }
}
