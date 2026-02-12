package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.annotation.AutoFill;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.enumeration.OperationType;
import com.sky.vo.DishVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface DishMapper {
    @Select("select count(*) from dish where category_id =#{id}")
    int getDishesCount(Long id);

    @AutoFill(OperationType.INSERT)
    void insert(Dish dish);

    /**
     * 菜品分页查询,涉及多表查询,需要重点学习!!!!
     *
     * @param dishPageQueryDTO
     * @return
     */
    Page<DishVO> dishPage(DishPageQueryDTO dishPageQueryDTO);


    /**
     * 根据id查询菜品
     * @param id
     * @return
     */
    @Select("select * from dish where id = #{id}")
    Dish getDishById(Long id);


    /**
     *  根据id删除菜品
     * @param ids
     */
    void deleteById(List<Long> ids);

    /**
     * 根据菜品id获取菜品销售状态
     * @param ids
     * @return
     */
    List<Integer> getStatusListByIds(List<Long> ids);

    @AutoFill(OperationType.UPDATE)
    void updateDish(Dish dish);

    /**
     * 管理端根据分类id查询菜品集合
     * @param categoryId
     * @return
     */
    @Select("select * from dish where category_id = #{categoryId}")
    List<Dish> getDishesByCategoryId(Long categoryId);

    /**
     * 用户端根据分类id查询菜品及其口味,只查询起售的菜品
     * @param dish
     * @return
     */
    List<DishVO> getDishesAndFlavorsByCategoryId(Dish dish);


    /**
     * 根据条件统计菜品数量
     * @param map
     * @return
     */
    Integer countByMap(Map<String,Object> map);
}
