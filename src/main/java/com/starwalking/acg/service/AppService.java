package com.starwalking.acg.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.starwalking.acg.model.dto.app.AppAddRequest;
import com.starwalking.acg.model.dto.app.AppQueryRequest;
import com.starwalking.acg.model.dto.app.AppUpdateRequest;
import com.starwalking.acg.model.entity.App;
import com.starwalking.acg.model.entity.User;
import com.starwalking.acg.model.vo.AppVO;

import java.util.List;

/**
 * 应用 服务层。
 *
 * @author <a href="https://github.com/starwalkingzhou">程序员小周</a>
 */
public interface AppService extends IService<App> {

    /**
     * 创建应用
     *
     * @param appAddRequest 创建请求
     * @param loginUser       当前登录用户
     * @return 新应用 id
     */
    long addApp(AppAddRequest appAddRequest, User loginUser);

    /**
     * 用户更新自己的应用
     *
     * @param appUpdateRequest 更新请求
     * @param loginUser        当前登录用户
     * @return 是否成功
     */
    boolean updateMyApp(AppUpdateRequest appUpdateRequest, User loginUser);

    /**
     * 用户删除自己的应用
     *
     * @param id        应用 id
     * @param loginUser 当前登录用户
     * @return 是否成功
     */
    boolean deleteMyApp(long id, User loginUser);

    /**
     * 校验应用存在并返回
     *
     * @param id 应用 id
     * @return 应用
     */
    App getAppById(long id);

    /**
     * 校验用户是否为应用创建者
     *
     * @param app       应用
     * @param loginUser 当前登录用户
     */
    void checkAppOwner(App app, User loginUser);

    AppVO getAppVO(App app);

    List<AppVO> getAppVOList(List<App> appList);

    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);
}
