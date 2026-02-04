package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.entity.DishFlavor;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.mapper.DishFlavorMapper;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.result.PageResult;
import com.sky.service.DishService;
import com.sky.vo.DishVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class DishServiceImpl implements DishService {
    @Autowired
    private DishMapper dishMapper;
    @Autowired
    private DishFlavorMapper dishFlavorMapper;
    @Autowired
    private SetmealDishMapper setmealDishMapper;

    /**
     * 新增菜品及口味
     * 涉及对两张表的insert操作,使用@Transactional创建事务,保证原子性
     *
     * @param dishDTO
     */
    @Override
    @Transactional
    public void addDishAndFlavor(DishDTO dishDTO) {
        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO, dish);//对象属性拷贝
        //默认禁售
        dish.setStatus(StatusConstant.DISABLE);
        //向菜品表插入一条数据
        dishMapper.insert(dish);

        //插入完成后,根据主键返回,自动将主键赋给dish(持久层方法形参)的对应属性
        //主键返回是指,在插入一条数据前后程序中的实体类并没有指定id,需要使用注解或标签属性的方式为实体类的id自动赋与插入数据库后生成的id
        //<insert>标签的三个属性:useGeneratedKeys="true":开启主键返回;keyProperty="id":指定实体类中对应主键名称;keyColumn="id":指定数据库表的主键名称
        //@Options注解(加在持久层方法上对方法形参进行主键返回):useGeneratedKeys="true":开启主键返回;keyProperty="id":指定实体类中对应主键名称;keyColumn="id":指定数据库表的主键名称
        Long dishId = dish.getId();


        //取出口味集合
        List<DishFlavor> dishFlavors = dishDTO.getFlavors();
        //判断一下集合是否为空,因为口味不是必须的
        if (dishFlavors != null && !dishFlavors.isEmpty()) {
            //批量插入之前,循环赋值dishId给集合中的每一个元素
            dishFlavors.forEach(dishFlavor -> {
                dishFlavor.setDishId(dishId);
            });
            //向口味表插入多条数据,batch意为批量插入
            dishFlavorMapper.insertBatch(dishFlavors);
        }
    }

    /**
     * 分页查询菜品
     *
     * @param dishPageQueryDTO
     * @return
     */
    @Override
    public PageResult dishPage(DishPageQueryDTO dishPageQueryDTO) {
        //开始分页
        PageHelper.startPage(dishPageQueryDTO.getPage(), dishPageQueryDTO.getPageSize());
        //分页查询
        Page<DishVO> rows = dishMapper.dishPage(dishPageQueryDTO);
        //返回分页查询结果
        return new PageResult(rows.getTotal(), rows.getResult());
    }

    /**
     * 批量删除菜品
     *
     * @param ids
     */
    @Override
    @Transactional
    public void deleteDishAndFlavor(List<Long> ids) {
        //判断菜品是否处于起售状态,如果有一个菜品处于起售状态,则不能删除,抛出异常
        List<Integer> statusList = dishMapper.getStatusListByIds(ids);
        for (Integer status : statusList) {
            if (status.equals(StatusConstant.ENABLE)) {
                throw new DeletionNotAllowedException(MessageConstant.DISH_ON_SALE);
            }
        }
        //判断是否关联套餐,如果有一个菜品关联了套餐,则不能删除,抛出异常
        List<Long> setmealIds = setmealDishMapper.getSetmealIdsByDishIds(ids);
        if (setmealIds != null && !setmealIds.isEmpty()) {
            throw new DeletionNotAllowedException(MessageConstant.DISH_BE_RELATED_BY_SETMEAL);
        }
        //根据菜品id批量删除菜品以及菜品关联的口味
        dishMapper.deleteById(ids);
        dishFlavorMapper.deleteByDishId(ids);
    }

    /**
     * 根据菜品id查询菜品及口味
     *
     * @param id
     * @return
     */
    @Override
    public DishVO getDishAndFlavorById(Long id) {
        //根据id先查询菜品表
        Dish dish = dishMapper.getDishById(id);
        //再根据id查询口味
        List<DishFlavor> flavors = dishFlavorMapper.getFlavorsByDishId(id);
        //封装信息
        DishVO dishVO = new DishVO();
        BeanUtils.copyProperties(dish, dishVO);//对象属性拷贝
        dishVO.setFlavors(flavors);
        return dishVO;
    }

    /**
     * 修改菜品信息及口味
     *
     * @param dishDTO
     */
    @Override
    @Transactional
    public void updateDishAndFlavor(DishDTO dishDTO) {
        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO, dish);//对象属性拷贝
        //修改菜品表
        dishMapper.updateDish(dish);
        //先全部删除原有口味
        List<Long> idList = new ArrayList<>();
        idList.add(dish.getId());//DishFlavorMapper中根据菜品id删除口味接口的参数是List集合,我这里就不再写一个新的接口了
        dishFlavorMapper.deleteByDishId(idList);
        //新增口味
        List<DishFlavor> dishFlavors = dishDTO.getFlavors();
        //判断一下集合是否为空,因为口味不是必须的
        if (dishFlavors != null && !dishFlavors.isEmpty()) {
            //批量插入之前,循环赋值菜品id给集合中的每一个元素
            //这里必须要设置口味关联的菜品id,因为前端新增口味时,会没有菜品id
            dishFlavors.forEach(dishFlavor -> {
                dishFlavor.setDishId(dishDTO.getId());
            });
            //向口味表插入多条数据,batch意为批量插入
            dishFlavorMapper.insertBatch(dishFlavors);
        }
    }

    /**
     * 启用禁用菜品
     *
     * @param status
     * @param id
     */
    @Override
    public void startAndStopDish(Integer status, Long id) {
        Dish dish = Dish.builder()
                .id(id)
                .status(status)
                .build();
        dishMapper.updateDish(dish);
    }

    /**
     * 管理端根据分类id查询菜品
     *
     * @param categoryId
     * @return
     */
    @Override
    public List<Dish> getDishesByCategoryId(Long categoryId) {
        return dishMapper.getDishesByCategoryId(categoryId);
    }

    /**
     * 用户端根据分类id查询菜品及其口味
     *
     * @param categoryId
     * @return
     */
    @Override
    public List<DishVO> getDishesAndFlavorsByCategoryId(Long categoryId) {
        //查询菜品集合
        List<DishVO> dishVOS = dishMapper.getDishesAndFlavorsByCategoryId(categoryId);
        //对于每一个菜品,查询其口味
        for (DishVO dishVO : dishVOS) {
            List<DishFlavor> dishFlavors = dishFlavorMapper.getFlavorsByDishId(dishVO.getId());
            dishVO.setFlavors(dishFlavors);
        }
        return dishVOS;
    }
}
