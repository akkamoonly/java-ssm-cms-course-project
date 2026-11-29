
package edu.course.lab.cms.content.spi;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 合入 A/B 后优先反射委托已有服务；否则使用 JDBC 实现。
 * 主代码不引用 taxonomy / identity 的类名，保证当前工程可编译。
 */
@Configuration
public class ContentCatalogConfiguration {
    @Bean
    public CategoryCatalog categoryCatalog(ObjectProvider<DataSource> dataSource, ApplicationContext context) {
        Object queryService = findBean(context, "edu.course.lab.cms.taxonomy.service.CategoryQueryService");
        if (queryService != null) {
            return new BridgingCategoryCatalog(queryService);
        }
        DataSource source = dataSource.getIfAvailable();
        if (source == null) {
            throw new IllegalStateException("未找到分类服务或数据源，无法装配 CategoryCatalog");
        }
        return new JdbcCategoryCatalog(source);
    }

    @Bean
    public LabTypeCatalog labTypeCatalog(ObjectProvider<DataSource> dataSource, ApplicationContext context) {
        Object labTypeService = findBean(context, "edu.course.lab.cms.identity.service.LabTypeService");
        if (labTypeService == null) {
            labTypeService = findBean(context, "edu.course.lab.cms.identity.LabTypeService");
        }
        if (labTypeService != null) {
            return new BridgingLabTypeCatalog(labTypeService);
        }
        DataSource source = dataSource.getIfAvailable();
        if (source == null) {
            throw new IllegalStateException("未找到实验室类别服务或数据源，无法装配 LabTypeCatalog");
        }
        return new JdbcLabTypeCatalog(source);
    }

    static Object findBean(ApplicationContext context, String className) {
        try {
            Class<?> type = Class.forName(className, false, context.getClassLoader());
            String[] names = context.getBeanNamesForType(type, true, false);
            if (names.length == 0) {
                return null;
            }
            return context.getBean(names[0], type);
        } catch (ClassNotFoundException ignored) {
            return null;
        }
    }

    static final class BridgingCategoryCatalog implements CategoryCatalog {
        private final Object delegate;

        BridgingCategoryCatalog(Object delegate) {
            this.delegate = delegate;
        }

        @Override
        public Optional<CategoryView> findById(long categoryId) {
            Optional<?> snapshot = invoke(delegate, "findById", new Class<?>[]{long.class}, categoryId);
            return snapshot.flatMap(item -> Optional.of(toView(item)));
        }

        @Override
        public boolean isPublishable(long categoryId) {
            Boolean result = invoke(delegate, "isPublishable", new Class<?>[]{long.class}, categoryId);
            return Boolean.TRUE.equals(result);
        }

        @Override
        public List<Long> effectiveCategoryIds(long parentId) {
            return invoke(delegate, "effectiveCategoryIds", new Class<?>[]{long.class}, parentId);
        }

        private static CategoryView toView(Object snapshot) {
            return new CategoryView(
                    ((Number) call(snapshot, "id")).longValue(),
                    ((Number) call(snapshot, "parentId")).longValue(),
                    (String) call(snapshot, "name"),
                    ((Number) call(snapshot, "sortOrder")).intValue(),
                    (Boolean) call(snapshot, "enabled"));
        }
    }

    static final class BridgingLabTypeCatalog implements LabTypeCatalog {
        private final Object delegate;

        BridgingLabTypeCatalog(Object delegate) {
            this.delegate = delegate;
        }

        @Override
        public boolean isValid(Long labTypeId) {
            Boolean result = invoke(delegate, "isValid", new Class<?>[]{Long.class}, labTypeId);
            return Boolean.TRUE.equals(result);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T invoke(Object target, String method, Class<?>[] types, Object... args) {
        try {
            Method handle = target.getClass().getMethod(method, types);
            return (T) handle.invoke(target, args);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause() == null ? exception : exception.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("调用 " + method + " 失败", cause);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("调用 " + method + " 失败", exception);
        }
    }

    private static Object call(Object target, String method) {
        try {
            return target.getClass().getMethod(method).invoke(target);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("读取 " + method + " 失败", exception);
        }
    }
}
