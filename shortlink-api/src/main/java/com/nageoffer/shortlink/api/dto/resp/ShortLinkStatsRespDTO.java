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

import lombok.Data;

import java.util.List;

/**
 * 短链接监控响应
 * 公众号：马丁玩编程，回复：加群，添加马哥微信（备注：link）获取项目资料
 */
@Data
public class ShortLinkStatsRespDTO {

    /**
     * pv
     */
    private Integer pv;

    /**
     * uv
     */
    private Integer uv;

    /**
     * uip
     */
    private Integer uip;

    /**
     * 小时统计
     */
    private List<ShortLinkStatsAccessDailyRespDTO> hourlyStats;

    /**
     * 日统计
     */
    private List<ShortLinkStatsAccessDailyRespDTO> dailyStats;

    /**
     * 浏览器统计
     */
    private List<ShortLinkStatsBrowserRespDTO> browserStats;

    /**
     * 操作系统统计
     */
    private List<ShortLinkStatsOsRespDTO> osStats;

    /**
     * 设备统计
     */
    private List<ShortLinkStatsDeviceRespDTO> deviceStats;

    /**
     * 地区统计
     */
    private List<ShortLinkStatsLocaleCNRespDTO> localeStats;

    /**
     * 访客统计
     */
    private List<ShortLinkStatsUvRespDTO> uvTypeStats;

    /**
     * 网络统计
     */
    private List<ShortLinkStatsNetworkRespDTO> networkStats;

    /**
     * Top IP统计
     */
    private List<ShortLinkStatsTopIpRespDTO> topIpStats;
}