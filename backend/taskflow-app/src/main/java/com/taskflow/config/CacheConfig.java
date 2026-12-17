package com.taskflow.config;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.*;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
/**
 * Redis cache wiring + resilience.
 * The connection factory parses REDIS_URL explicitly (rediss://default:password@host:6379,
 * as issued by Upstash): TLS when the scheme is rediss, URL-decoded password, and the
 * "default" ACL username omitted (Upstash expects password-only AUTH for it).
 * A cache must never break the API: if Redis is unreachable, log and fall through to the DB.
 */
@Configuration
public class CacheConfig implements CachingConfigurer{
 private static final Logger log=LoggerFactory.getLogger(CacheConfig.class);

 @Bean
 @ConditionalOnProperty(name="spring.cache.type",havingValue="redis")
 LettuceConnectionFactory redisConnectionFactory(@Value("${spring.data.redis.url:}") String redisUrl){
  URI uri=URI.create(redisUrl.trim());
  boolean ssl="rediss".equalsIgnoreCase(uri.getScheme());
  RedisStandaloneConfiguration standalone=new RedisStandaloneConfiguration();
  standalone.setHostName(uri.getHost());
  standalone.setPort(uri.getPort()>0?uri.getPort():6379);
  String userInfo=uri.getRawUserInfo();
  if(userInfo!=null&&!userInfo.isBlank()){
   int colon=userInfo.indexOf(':');
   if(colon>=0){
    String username=URLDecoder.decode(userInfo.substring(0,colon),StandardCharsets.UTF_8);
    String password=URLDecoder.decode(userInfo.substring(colon+1),StandardCharsets.UTF_8);
    if(!username.isBlank()&&!"default".equals(username)) standalone.setUsername(username);
    if(!password.isBlank()) standalone.setPassword(password);
   }else{
    standalone.setPassword(URLDecoder.decode(userInfo,StandardCharsets.UTF_8));
   }
  }
  LettuceClientConfiguration.LettuceClientConfigurationBuilder client=
    LettuceClientConfiguration.builder().commandTimeout(Duration.ofSeconds(3));
  if(ssl) client.useSsl();
  log.info("Redis cache configured at {}:{} (ssl={})",standalone.getHostName(),standalone.getPort(),ssl);
  return new LettuceConnectionFactory(standalone,client.build());
 }

 private static String rootCause(Throwable e){
  StringBuilder sb=new StringBuilder();
  for(Throwable t=e;t!=null;t=t.getCause()){
   if(sb.length()>0) sb.append(" <- ");
   sb.append(t.getClass().getSimpleName()).append(": ").append(t.getMessage());
   if(t.getCause()==t) break;
  }
  return sb.toString();
 }
 @Override public CacheErrorHandler errorHandler(){
  return new CacheErrorHandler(){
   @Override public void handleCacheGetError(RuntimeException e,Cache cache,Object key){
     log.warn("Cache GET failed [{} key={}]: {}",cache.getName(),key,rootCause(e)); }
   @Override public void handleCachePutError(RuntimeException e,Cache cache,Object key,Object value){
     log.warn("Cache PUT failed [{} key={}]: {}",cache.getName(),key,rootCause(e)); }
   @Override public void handleCacheEvictError(RuntimeException e,Cache cache,Object key){
     log.warn("Cache EVICT failed [{} key={}]: {}",cache.getName(),key,rootCause(e)); }
   @Override public void handleCacheClearError(RuntimeException e,Cache cache){
     log.warn("Cache CLEAR failed [{}]: {}",cache.getName(),rootCause(e)); }
  };
 }
}
