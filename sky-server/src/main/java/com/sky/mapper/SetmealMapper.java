package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.annotation.AutoFill;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Setmeal;
import com.sky.enumeration.OperationType;
import com.sky.vo.DishItemVO;
import com.sky.vo.SetmealVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SetmealMapper {
    @Select("select count(*) from setmeal where category_id=#{id}")
    int getSetMeal(Long id);

    /**
     * 套餐分页查询
     *
     * @param setmealPageQueryDTO
     * @return
     */
    Page<SetmealVO> pageQuery(SetmealPageQueryDTO setmealPageQueryDTO);

    @AutoFill(OperationType.INSERT)
    void insert(Setmeal setmeal);

    /**
     * 根据套餐id查询套餐状态
     *
     * @param ids
     * @return
     */
    List<Integer> getStatusListByIds(List<Long> ids);

    /**
     * 根据套餐id删除套餐
     *
     * @param ids
     */
    void deleteSetmealByIds(List<Long> ids);

    /**
     * 根据套餐id查询出套餐信息,多表查询,需要查询category表的name字段
     *
     * @param id
     * @return
     */
    SetmealVO getSetmealById(Long id);

    /**
     * 修改套餐信息
     *
     * @param setmeal
     */
    @AutoFill(OperationType.UPDATE)
    void updateSetmeal(Setmeal setmeal);

    /**
     * 根据套餐id取菜品状态
     *
     * @param id
     * @return
     */
    List<Integer> getDishStatusBySetmealId(Long id);

    /**
     * 根据分类id查询套餐集合,只查询起售状态的套餐
     *
     * @param setmeal
     * @return
     */
    List<Setmeal> getSetmealListByCategoryId(Setmeal setmeal);

    /**
     * 根据套餐id查询套餐信息
     *
     * @param setmealId
     * @return
     */
    @Select("select * from setmeal where id=#{setmealId}")
    Setmeal getSetmealBySetmealId(Long setmealId);


    /**
     * 根据条件统计套餐数量
     *
     * @param map
     * @return
     */
    Integer countByMap(Map<String, Object> map);
}
