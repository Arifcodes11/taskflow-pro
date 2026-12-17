package com.taskflow.config;
import org.slf4j.*;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;
/**
 * A cache must never break the API: if Redis is unreachable or a value cannot be
 * (de)serialized, log it and fall through to the database instead of failing the request.
 */
@Configuration
public class CacheConfig implements CachingConfigurer{
 private static final Logger log=LoggerFactory.getLogger(CacheConfig.class);
 @Override public CacheErrorHandler errorHandler(){
  return new CacheErrorHandler(){
   @Override public void handleCacheGetError(RuntimeException e,Cache cache,Object key){
     log.warn("Cache GET failed [{} key={}]: {}",cache.getName(),key,e.toString()); }
   @Override public void handleCachePutError(RuntimeException e,Cache cache,Object key,Object value){
     log.warn("Cache PUT failed [{} key={}]: {}",cache.getName(),key,e.toString()); }
   @Override public void handleCacheEvictError(RuntimeException e,Cache cache,Object key){
     log.warn("Cache EVICT failed [{} key={}]: {}",cache.getName(),key,e.toString()); }
   @Override public void handleCacheClearError(RuntimeException e,Cache cache){
     log.warn("Cache CLEAR failed [{}]: {}",cache.getName(),e.toString()); }
  };
 }
}
