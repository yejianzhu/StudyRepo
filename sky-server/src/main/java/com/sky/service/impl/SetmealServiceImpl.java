package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.exception.SetmealEnableFailedException;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.SetmealService;
import com.sky.vo.DishItemVO;
import com.sky.vo.SetmealVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class SetmealServiceImpl implements SetmealService {
    @Autowired
    private SetmealMapper setmealMapper;
    @Autowired
    private SetmealDishMapper setmealDishMapper;

    /**
     * 套餐分页查询
     *
     * @param setmealPageQueryDTO
     * @return
     */
    @Override
    public PageResult setmealPage(SetmealPageQueryDTO setmealPageQueryDTO) {
        //开始分页
        PageHelper.startPage(setmealPageQueryDTO.getPage(), setmealPageQueryDTO.getPageSize());
        //分页查询
        Page<SetmealVO> rows = setmealMapper.pageQuery(setmealPageQueryDTO);
        //封装并返回数据
        return new PageResult(rows.getTotal(), rows.getResult());
    }

    /**
     * 新增套餐
     *
     * @param setmealDTO
     */
    @Override
    @Transactional
    public void addSetmeal(SetmealDTO setmealDTO) {
        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(setmealDTO, setmeal);//对象属性拷贝
        //套餐默认为停售状态
        setmeal.setStatus(StatusConstant.DISABLE);
        //插入套餐信息
        setmealMapper.insert(setmeal);
        //主键返回
        Long setmealId = setmeal.getId();

        //插入与套餐关联的菜品信息,拿到套餐的主键后遍历赋值
        List<SetmealDish> dishes = setmealDTO.getSetmealDishes();
        //判断菜品是否为空,如果不为空则插入
        if (dishes != null && !dishes.isEmpty()) {
            dishes.forEach(dish -> {
                dish.setSetmealId(setmealId);
            });
            setmealDishMapper.insert(dishes);
        }
    }

    /**
     * 批量删除套餐
     *
     * @param ids
     */
    @Override
    @Transactional
    public void deleteSetmealByIds(List<Long> ids) {
        //如果传过来的是空值(接口文档要求至少传一个id过来,但前端没有做校验,可能会传空值过来)
        if (ids == null || ids.isEmpty()) {
            throw new DeletionNotAllowedException(MessageConstant.SETMEAL_NO_SELECTED);
        }
        //通过套餐id查询套餐状态,如果存在一个套餐处于起售状态,则不能删除,抛出异常
        List<Integer> statusList = setmealMapper.getStatusListByIds(ids);
        for (Integer status : statusList) {
            if (status.equals(StatusConstant.ENABLE)) {
                throw new DeletionNotAllowedException(MessageConstant.SETMEAL_ON_SALE);
            }
        }
        //根据套餐id删除套餐
        setmealMapper.deleteSetmealByIds(ids);
        //根据套餐id删除套餐菜品关联表的信息
        setmealDishMapper.deleteSetmealAndDishByIds(ids);
    }

    /**
     * 根据套餐id查询套餐信息(包括关联的菜品)
     *
     * @param id
     * @return
     */
    @Override
    public SetmealVO getSetmealById(Long id) {
        //根据id查询出套餐信息,多表查询,涉及category表
        SetmealVO setmealVO = setmealMapper.getSetmealById(id);
        //根据id查询出关联的菜品信息
        List<SetmealDish> setmealDishes = setmealDishMapper.getDishesBySetmealId(id);
        //封装数据并返回
        setmealVO.setSetmealDishes(setmealDishes);
        return setmealVO;
    }

    /**
     * 修改菜品信息
     *
     * @param setmealDTO
     */
    @Override
    @Transactional
    public void updateSetmeal(SetmealDTO setmealDTO) {
        //对象属性拷贝到实体类
        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(setmealDTO, setmeal);
        //根据id修改套餐表的信息
        setmealMapper.updateSetmeal(setmeal);
        //根据套餐id删除套餐菜品联系表的信息
        List<Long> setmealId = new ArrayList<>();
        setmealId.add(setmeal.getId());
        setmealDishMapper.deleteSetmealAndDishByIds(setmealId);
        //先为每一个菜品关联套餐id,插入套餐菜品联系信息
        List<SetmealDish> dishes = setmealDTO.getSetmealDishes();
        if (dishes != null && !dishes.isEmpty()) {
            dishes.forEach(dish -> {
                dish.setSetmealId(setmealDTO.getId());
            });
            setmealDishMapper.insert(dishes);
        }
    }

    /**
     * 起售停售套餐
     *
     * @param status
     * @param id
     */
    @Override
    public void startAndStop(Integer status, Long id) {
        //若status为起售状态,先根据套餐id查询关联的菜品是否处于停售状态
        //若存在一个菜品处于停售状态,则套餐不能起售,抛出异常
        if (status.equals(StatusConstant.ENABLE)) {
            List<Integer> statusList = setmealMapper.getDishStatusBySetmealId(id);
            for (Integer dishStatus : statusList) {
                if (dishStatus.equals(StatusConstant.DISABLE)) {
                    throw new SetmealEnableFailedException(MessageConstant.SETMEAL_ENABLE_FAILED);
                }
            }
        }
        //停售套餐或套餐中所有菜品均为停售状态,修改套餐状态
        Setmeal setmeal = Setmeal.builder()
                .id(id)
                .status(status)
                .build();
        setmealMapper.updateSetmeal(setmeal);
    }

    /**
     * 根据分类id查询套餐集合,只查询起售状态的套餐
     *
     * @param setmeal
     * @return
     */
    @Override
    public List<Setmeal> getSetmealListByCategoryId(Setmeal setmeal) {
        return setmealMapper.getSetmealListByCategoryId(setmeal);
    }

    /**
     * 根据套餐id查询包含的菜品
     *
     * @param id
     * @return
     */
    @Override
    public List<DishItemVO> getDishItemsBySetmealId(Long id) {
        return setmealDishMapper.getDishItemsBySetmealId(id);
    }
}
