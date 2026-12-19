package cn.springcamp.redisresolver;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DemoRepository extends JpaRepository<DemoEntity, Long> {
    @Cacheable(value = "testCache", key = "#p0", unless = "#result == null")
    Optional<DemoEntity> findById(Long id);

    // 与 CrudRepository.save(S) 保持相同的泛型签名，才是合法覆盖（这样 @CacheEvict 才挂在真正的 save 方法上）
    @Override
    @CacheEvict(value = "testCache", cacheResolver = "customCacheResolver", key = "#p0.id")
    <S extends DemoEntity> S save(S entity);
}