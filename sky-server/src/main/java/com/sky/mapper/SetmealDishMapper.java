package com.sky.mapper;

import com.sky.entity.SetmealDish;
import com.sky.vo.DishItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SetmealDishMapper {

    /**
     * 根据菜品id查询出对应的套餐id
     * @param ids
     * @return
     */
    List<Long> getSetmealIdsByDishIds(List<Long> ids);

    void insert(List<SetmealDish> dishes);


    /**
     * 根据套餐id删除套餐和菜品关联信息
     * @param ids
     */
    void deleteSetmealAndDishByIds(List<Long> ids);

    /**
     * 根据套餐id查询与之关联的菜品
     * @param setmealId
     * @return
     */
    List<SetmealDish> getDishesBySetmealId(Long setmealId);

    /**
     * 用户端根据套餐id查询被包含的菜品
     * @param setmealId
     * @return
     */
    List<DishItemVO> getDishItemsBySetmealId(Long setmealId);
}
