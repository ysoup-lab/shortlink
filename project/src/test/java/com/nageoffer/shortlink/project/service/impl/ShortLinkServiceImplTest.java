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

package com.nageoffer.shortlink.project.service.impl;

import cn.hutool.core.lang.UUID;
import com.nageoffer.shortlink.project.config.GotoDomainWhiteListConfiguration;
import com.nageoffer.shortlink.project.dao.mapper.ShortLinkGotoMapper;
import com.nageoffer.shortlink.project.dto.biz.ShortLinkStatsRecordDTO;
import com.nageoffer.shortlink.project.mq.producer.ShortLinkStatsSaveProducer;
import com.nageoffer.shortlink.project.toolkit.LinkUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.SetOperations;

import java.util.Date;

import static org.junit.Assert.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static reactor.core.publisher.Mono.when;

@ExtendWith(MockitoExtension.class)
class ShortLinkServiceImplTest {

    @Mock
    private RBloomFilter<String> shortUriCreateCachePenetrationBloomFilter;

    @Mock
    private RBloomFilter<String> shortLinkAccessIpBloomFilter;

    @Mock
    private ShortLinkGotoMapper shortLinkGotoMapper;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private RedissonClient redissonClient;

    @Mock
    private ShortLinkStatsSaveProducer shortLinkStatsSaveProducer;

    @Mock
    private GotoDomainWhiteListConfiguration gotoDomainWhiteListConfiguration;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private ShortLinkServiceImpl shortLinkService;

    @Test
    void testBuildLinkStatsRecordAndSetUserWithBloomFilter() {
        // 模拟请求参数
        String fullShortUrl = "test.com/abc123";
        String remoteAddr = "192.168.1.1";
        String ipKey = fullShortUrl + ":" + remoteAddr;

        // 模拟Cookie不存在的情况
        when(request.getCookies()).thenReturn(null);

        // 模拟IP首次访问，布隆过滤器中不存在该IP
        when(shortLinkAccessIpBloomFilter.contains(ipKey)).thenReturn(false);

        // 模拟Redis Set操作，返回1表示首次添加
        SetOperations<String, String> setOperations = mock(SetOperations.class);
        when(stringRedisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.add(eq("uip:test.com/abc123"), eq(remoteAddr))).thenReturn(1L);

        // 模拟IP获取
        try (MockedStatic<LinkUtil> mockedLinkUtil = mockStatic(LinkUtil.class)) {
            mockedLinkUtil.when(() -> LinkUtil.getActualIp(request)).thenReturn(remoteAddr);
            mockedLinkUtil.when(() -> LinkUtil.getOs(request)).thenReturn("Windows 10");
            mockedLinkUtil.when(() -> LinkUtil.getBrowser(request)).thenReturn("Chrome");
            mockedLinkUtil.when(() -> LinkUtil.getDevice(request)).thenReturn("PC");
            mockedLinkUtil.when(() -> LinkUtil.getNetwork(request)).thenReturn("WIFI");

            // 调用方法
            ShortLinkStatsRecordDTO result = shortLinkService.buildLinkStatsRecordAndSetUser(fullShortUrl, request, response);

            // 验证结果
            assertNotNull(result);
            assertEquals(fullShortUrl, result.getFullShortUrl());
            assertNotNull(result.getUv());
            assertTrue(result.getUvFirstFlag());
            assertTrue(result.getUipFirstFlag());
            assertEquals(remoteAddr, result.getRemoteAddr());
            assertEquals("Windows 10", result.getOs());
            assertEquals("Chrome", result.getBrowser());
            assertEquals("PC", result.getDevice());
            assertEquals("WIFI", result.getNetwork());
            assertNotNull(result.getCurrentDate());

            // 验证Redis Set操作被调用
            verify(setOperations, times(1)).add(eq("uip:test.com/abc123"), eq(remoteAddr));

            // 验证布隆过滤器操作被调用
            verify(shortLinkAccessIpBloomFilter, times(1)).contains(ipKey);
            verify(shortLinkAccessIpBloomFilter, times(1)).add(ipKey);
        }
    }

    @Test
    void testBuildLinkStatsRecordAndSetUserWithExistingIp() {
        // 模拟请求参数
        String fullShortUrl = "test.com/abc123";
        String remoteAddr = "192.168.1.1";
        String ipKey = fullShortUrl + ":" + remoteAddr;

        // 模拟Cookie不存在的情况
        when(request.getCookies()).thenReturn(null);

        // 模拟IP非首次访问，布隆过滤器中存在该IP
        when(shortLinkAccessIpBloomFilter.contains(ipKey)).thenReturn(true);

        // 模拟IP获取
        try (MockedStatic<LinkUtil> mockedLinkUtil = mockStatic(LinkUtil.class)) {
            mockedLinkUtil.when(() -> LinkUtil.getActualIp(request)).thenReturn(remoteAddr);
            mockedLinkUtil.when(() -> LinkUtil.getOs(request)).thenReturn("Windows 10");
            mockedLinkUtil.when(() -> LinkUtil.getBrowser(request)).thenReturn("Chrome");
            mockedLinkUtil.when(() -> LinkUtil.getDevice(request)).thenReturn("PC");
            mockedLinkUtil.when(() -> LinkUtil.getNetwork(request)).thenReturn("WIFI");

            // 调用方法
            ShortLinkStatsRecordDTO result = shortLinkService.buildLinkStatsRecordAndSetUser(fullShortUrl, request, response);

            // 验证结果
            assertNotNull(result);
            assertEquals(fullShortUrl, result.getFullShortUrl());
            assertNotNull(result.getUv());
            assertTrue(result.getUvFirstFlag());
            assertFalse(result.getUipFirstFlag()); // 非首次访问，UIP标识为false
            assertEquals(remoteAddr, result.getRemoteAddr());

            // 验证Redis Set操作未被调用
            verify(stringRedisTemplate, never()).opsForSet();

            // 验证布隆过滤器操作被调用
            verify(shortLinkAccessIpBloomFilter, times(1)).contains(ipKey);
            verify(shortLinkAccessIpBloomFilter, never()).add(anyString()); // 非首次访问，不添加到布隆过滤器
        }
    }
}