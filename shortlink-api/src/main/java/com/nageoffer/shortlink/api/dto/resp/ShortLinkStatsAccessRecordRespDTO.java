/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.nageoffer.shortlink.api.dto.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 短链接监控访问记录响应
 * 公众号：马丁玩编程，回复：加群，添加马哥微信（备注：link）获取项目资料
 */
@Data
public class ShortLinkStatsAccessRecordRespDTO {

    /**
     * ID
     */
    @ExcelIgnore
    private Long id;

    /**
     * 完整短链接
     */
    @ExcelProperty(value = "短链接")
    private String fullShortUrl;

    /**
     * 分组标识
     */
    @ExcelIgnore
    private String gid;

    /**
     * 原始链接
     */
    @ExcelProperty(value = "原始链接")
    private String originUrl;

    /**
     * 用户信息
     */
    @ExcelProperty(value = "用户信息")
    private String user;

    /**
     * 浏览器
     */
    @ExcelProperty(value = "浏览器")
    private String browser;

    /**
     * 操作系统
     */
    @ExcelProperty(value = "操作系统")
    private String os;

    /**
     * 设备
     */
    @ExcelProperty(value = "设备")
    private String device;

    /**
     * 网络
     */
    @ExcelProperty(value = "网络")
    private String network;

    /**
     * 地区
     */
    @ExcelProperty(value = "地区")
    private String locale;

    /**
     * IP
     */
    @ExcelProperty(value = "IP")
    private String ip;

    /**
     * 访问时间
     */
    @ExcelProperty(value = "访问时间")
    private Date accessTime;
}