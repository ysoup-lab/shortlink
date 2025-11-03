package com.nageoffer.shortlink.project.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.StrBuilder;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nageoffer.shortlink.project.common.convention.exception.ClientException;
import com.nageoffer.shortlink.project.common.convention.exception.ServiceException;
import com.nageoffer.shortlink.project.dao.entity.ShortLinkDO;
import com.nageoffer.shortlink.project.dao.entity.ShortLinkGotoDO;
import com.nageoffer.shortlink.project.dao.mapper.ShortLinkGotoMapper;
import com.nageoffer.shortlink.project.dao.mapper.ShortLinkMapper;
import com.nageoffer.shortlink.project.dto.req.ShortLinkBatchCreateReqDTO;
import com.nageoffer.shortlink.project.dto.req.ShortLinkCreateReqDTO;
import com.nageoffer.shortlink.project.dto.req.ShortLinkPageReqDTO;
import com.nageoffer.shortlink.project.dto.resp.ShortLinkBatchCreateRespDTO;
import com.nageoffer.shortlink.project.dto.resp.ShortLinkCreateRespDTO;
import com.nageoffer.shortlink.project.dto.resp.ShortLinkGroupCountQueryRespDTO;
import com.nageoffer.shortlink.project.dto.resp.ShortLinkPageRespDTO;
import com.nageoffer.shortlink.project.toolkit.HashUtil;
import com.nageoffer.shortlink.project.toolkit.LinkUtil;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static com.nageoffer.shortlink.project.common.constant.RedisKeyConstant.GOTO_IS_NULL_SHORT_LINK_KEY;
import static com.nageoffer.shortlink.project.common.constant.RedisKeyConstant.GOTO_SHORT_LINK_KEY;
import static com.nageoffer.shortlink.project.common.constant.RedisKeyConstant.LOCK_GOTO_SHORT_LINK_KEY;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShortLinkServiceImplTest {

    @InjectMocks
    private ShortLinkServiceImpl shortLinkService;

    @Mock
    private ShortLinkMapper shortLinkMapper;

    @Mock
    private ShortLinkGotoMapper shortLinkGotoMapper;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private RedissonClient redissonClient;

    @Mock
    private RBloomFilter<String> shortUriCreateCachePenetrationBloomFilter;

    @Mock
    private RLock lock;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(shortLinkService, "createShortLinkDefaultDomain", "short.link");
        when(redissonClient.getLock(anyString())).thenReturn(lock);
    }

    @Test
    void testGetFavicon_NullUrl() {
        String result = shortLinkService.getFavicon(null);
        assertNull(result);
    }

    @Test
    void testGetFavicon_EmptyUrl() {
        String result = shortLinkService.getFavicon("");
        assertNull(result);
    }

    @Test
    void testGetFavicon_InvalidUrl() {
        String result = shortLinkService.getFavicon("invalid-url");
        assertNull(result);
    }

    @Test
    void testBatchCreateShortLink_NullOriginUrls() {
        ShortLinkBatchCreateReqDTO requestParam = new ShortLinkBatchCreateReqDTO();
        requestParam.setOriginUrls(null);

        ShortLinkBatchCreateRespDTO result = shortLinkService.batchCreateShortLink(requestParam);

        assertNotNull(result);
        assertEquals(0, result.getTotal());
        assertTrue(result.getBaseLinkInfos().isEmpty());
    }

    @Test
    void testBatchCreateShortLink_EmptyOriginUrls() {
        ShortLinkBatchCreateReqDTO requestParam = new ShortLinkBatchCreateReqDTO();
        requestParam.setOriginUrls(new ArrayList<>());

        ShortLinkBatchCreateRespDTO result = shortLinkService.batchCreateShortLink(requestParam);

        assertNotNull(result);
        assertEquals(0, result.getTotal());
        assertTrue(result.getBaseLinkInfos().isEmpty());
    }

    @Test
    void testBatchCreateShortLink_OriginUrlsLongerThanDescribes() {
        ShortLinkBatchCreateReqDTO requestParam = new ShortLinkBatchCreateReqDTO();
        List<String> originUrls = new ArrayList<>();
        originUrls.add("https://example.com");
        originUrls.add("https://example.org");
        originUrls.add("https://example.net");
        requestParam.setOriginUrls(originUrls);

        List<String> describes = new ArrayList<>();
        describes.add("描述1");
        describes.add("描述2");
        requestParam.setDescribes(describes);

        ShortLinkCreateReqDTO createReqDTO = BeanUtil.toBean(requestParam, ShortLinkCreateReqDTO.class);
        createReqDTO.setOriginUrl(originUrls.get(0));
        createReqDTO.setDescribe(describes.get(0));

        ShortLinkCreateRespDTO createRespDTO = new ShortLinkCreateRespDTO();
        createRespDTO.setFullShortUrl("http://short.link/abc123");
        createRespDTO.setOriginUrl(originUrls.get(0));
        createRespDTO.setGid("group1");

        when(shortUriCreateCachePenetrationBloomFilter.contains(anyString())).thenReturn(false);
        when(shortLinkMapper.insert(any())).thenReturn(1);
        when(shortLinkGotoMapper.insert(any())).thenReturn(1);

        ShortLinkBatchCreateRespDTO result = shortLinkService.batchCreateShortLink(requestParam);

        assertNotNull(result);
        assertEquals(3, result.getTotal());
        assertEquals(3, result.getBaseLinkInfos().size());
        assertNull(result.getBaseLinkInfos().get(2).getDescribe());
    }

    @Test
    void testCreateShortLink_NullRequestParam() {
        ClientException exception = assertThrows(ClientException.class, () -> {
            shortLinkService.createShortLink(null);
        });
        assertEquals("创建短链接请求参数不能为空", exception.getMessage());
    }

    @Test
    void testCreateShortLink_NullOriginUrl() {
        ShortLinkCreateReqDTO requestParam = new ShortLinkCreateReqDTO();
        requestParam.setOriginUrl(null);
        requestParam.setGid("group1");

        ClientException exception = assertThrows(ClientException.class, () -> {
            shortLinkService.createShortLink(requestParam);
        });
        assertEquals("原始链接不能为空", exception.getMessage());
    }

    @Test
    void testCreateShortLink_EmptyOriginUrl() {
        ShortLinkCreateReqDTO requestParam = new ShortLinkCreateReqDTO();
        requestParam.setOriginUrl("");
        requestParam.setGid("group1");

        ClientException exception = assertThrows(ClientException.class, () -> {
            shortLinkService.createShortLink(requestParam);
        });
        assertEquals("原始链接不能为空", exception.getMessage());
    }

    @Test
    void testCreateShortLink_NullGid() {
        ShortLinkCreateReqDTO requestParam = new ShortLinkCreateReqDTO();
        requestParam.setOriginUrl("https://example.com");
        requestParam.setGid(null);

        ClientException exception = assertThrows(ClientException.class, () -> {
            shortLinkService.createShortLink(requestParam);
        });
        assertEquals("短链接分组不能为空", exception.getMessage());
    }

    @Test
    void testCreateShortLink_EmptyGid() {
        ShortLinkCreateReqDTO requestParam = new ShortLinkCreateReqDTO();
        requestParam.setOriginUrl("https://example.com");
        requestParam.setGid("");

        ClientException exception = assertThrows(ClientException.class, () -> {
            shortLinkService.createShortLink(requestParam);
        });
        assertEquals("短链接分组不能为空", exception.getMessage());
    }

    @Test
    void testPageShortLink_NullRequestParam() {
        ClientException exception = assertThrows(ClientException.class, () -> {
            shortLinkService.pageShortLink(null);
        });
        assertEquals("分页查询短链接请求参数不能为空", exception.getMessage());
    }

    @Test
    void testPageShortLink_NullResultPage() {
        ShortLinkPageReqDTO requestParam = new ShortLinkPageReqDTO();
        when(shortLinkMapper.pageLink(requestParam)).thenReturn(null);

        IPage<ShortLinkPageRespDTO> result = shortLinkService.pageShortLink(requestParam);

        assertNotNull(result);
        assertEquals(0, result.getTotal());
        assertTrue(result.getRecords().isEmpty());
    }

    @Test
    void testPageShortLink_NullDomain() {
        ShortLinkPageReqDTO requestParam = new ShortLinkPageReqDTO();
        IPage<ShortLinkDO> resultPage = new Page<>();
        ShortLinkDO shortLinkDO = new ShortLinkDO();
        shortLinkDO.setDomain(null);
        resultPage.setRecords(List.of(shortLinkDO));
        when(shortLinkMapper.pageLink(requestParam)).thenReturn(resultPage);

        IPage<ShortLinkPageRespDTO> result = shortLinkService.pageShortLink(requestParam);

        assertNotNull(result);
        assertEquals(1, result.getTotal());
        assertNotNull(result.getRecords().get(0));
        assertNull(result.getRecords().get(0).getDomain());
    }

    @Test
    void testListGroupShortLinkCount_NullRequestParam() {
        List<ShortLinkGroupCountQueryRespDTO> result = shortLinkService.listGroupShortLinkCount(null);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testListGroupShortLinkCount_EmptyRequestParam() {
        List<ShortLinkGroupCountQueryRespDTO> result = shortLinkService.listGroupShortLinkCount(new ArrayList<>());
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }
}
