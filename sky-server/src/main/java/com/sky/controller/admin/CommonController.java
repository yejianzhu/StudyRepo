package com.sky.controller.admin;

import com.sky.constant.MessageConstant;
import com.sky.result.Result;
import com.sky.utils.AliOssUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

/**
 * 通用接口
 */

@Slf4j
@RestController
@RequestMapping("/admin/common")
public class CommonController {
    @Autowired//依赖注入阿里云工具类
    private AliOssUtil aliOssUtil;

    /**
     *  文件上传到阿里云OSS
     *  首先在yml文件中配置好endpoint(OSS地域节点地址)、AccessKey ID（访问密钥ID）、AccessKey Secret（访问密钥密钥）和存储空间名称Bucket
     *  再写一个阿里云OSS属性类com.sky.properties.AliOssProperties,将该属性类注入yml文件配置好的数据,并加入IOC容器管理
     *  再写一个OSS工具类com.sky.utils.AliOssUtil,执行具体的上传OSS的任务
     *  再写一个OSS配置类com.sky.config.OssConfiguration,在程序启动时自动调用带@Bean的方法,创建AliOssUtil工具类,并加入IOC容器,控制器中依赖注入即可
     *  前端传来的文件要用MultipartFile类接受,无需要使用@RequestBody注解
     * @param file 上传的文件
     * @return
     */
    @PostMapping("/upload")
    public Result<String> upload(MultipartFile file) {
        log.info("文件上传:{}", file);
        try {
            //获取原始文件名
            String originalFilename = file.getOriginalFilename();
            //获取原始文件名的后缀
            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            //构造新的文件名称
            String objectName = UUID.randomUUID().toString() + extension;
            //文件的请求路径
            String filePath = aliOssUtil.upload(file.getBytes(), objectName);
            return Result.success(filePath);
        } catch (IOException e) {
            log.error("文件上传失败", e);
            return Result.error(MessageConstant.UPLOAD_FAILED);
        }
    }
}
