package com.sky.config;

import com.sky.properties.AliOssProperties;
import com.sky.utils.AliOssUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云OSS配置类
 * 项目启动时,会自动调用带有@Bean注解的aliOssUtil方法创建AliOssUtil实例对象并加入IOC容器(因为有@Bean注解)
 * 由于有@Bean注解,所以参数aliOssProperties无需@Autowired注解即可进行依赖注入(前提时AliOssProperties加入了IOC容器)
 */
@Slf4j
@Configuration//配置类,在项目加载的时候,配置好一些信息
public class OssConfiguration {

    @Bean//将该方法的返回值类型加入IOC容器管理
    @ConditionalOnMissingBean//保证IOC容器只有一个该类的bean
    public AliOssUtil aliOssUtil(AliOssProperties aliOssProperties) {
        log.info("开始创建阿里云文件上传工具类对象:{}", aliOssProperties);
        return new AliOssUtil(aliOssProperties.getEndpoint(),
                aliOssProperties.getAccessKeyId(),
                aliOssProperties.getAccessKeySecret(),
                aliOssProperties.getBucketName());
    }
}
