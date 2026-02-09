package com.sky.service.impl;

import com.sky.context.BaseContext;
import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.ShoppingCart;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.mapper.ShoppingCartMapper;
import com.sky.service.ShoppingCartService;
import com.sky.vo.SetmealVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ShoppingCartServiceImpl implements ShoppingCartService {

    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private DishMapper dishMapper;
    @Autowired
    private SetmealMapper setmealMapper;

    /**
     * 添加单条商品到购物车
     *
     * @param shoppingCartDTO
     */
    @Override
    public void addShoppingCart(ShoppingCartDTO shoppingCartDTO) {
        ShoppingCart shoppingCart = new ShoppingCart();
        BeanUtils.copyProperties(shoppingCartDTO, shoppingCart);//对象属性拷贝
        shoppingCart.setUserId(BaseContext.getCurrentId());//指定购物车的用户id
        //先判断当前加入购物车的商品是否已经存在,只能查询出单条数据
        List<ShoppingCart> shoppingCarts = shoppingCartMapper.selectShoppingCartList(shoppingCart);

        if (shoppingCarts != null && !shoppingCarts.isEmpty()) {
            //如果已经存在,只需将数量加一
            ShoppingCart cart = shoppingCarts.get(0);
            cart.setNumber(cart.getNumber() + 1);
            shoppingCartMapper.updateNumber(cart);
        } else {
            //如果不存在需要插入一条购物车项数据
            //判断本次添加到购物车的是菜品还是套餐
            Long dishId = shoppingCartDTO.getDishId();
            if (dishId != null) {
                //本次添加到购物车的是菜品
                Dish dish = dishMapper.getDishById(dishId);
                shoppingCart.setName(dish.getName());
                shoppingCart.setImage(dish.getImage());
                shoppingCart.setAmount(dish.getPrice());

            } else {
                //本次添加到购物车的是套餐
                Long setmealId = shoppingCartDTO.getSetmealId();
                Setmeal setmeal = setmealMapper.getSetmealBySetmealId(setmealId);
                shoppingCart.setName(setmeal.getName());
                shoppingCart.setImage(setmeal.getImage());
                shoppingCart.setAmount(setmeal.getPrice());
            }
            shoppingCart.setNumber(1);//第一次添加,数量为1
            shoppingCart.setCreateTime(LocalDateTime.now());
            List<ShoppingCart> shoppingCartList = new ArrayList<ShoppingCart>();
            shoppingCartList.add(shoppingCart);
            shoppingCartMapper.insert(shoppingCartList);
        }
    }

    /**
     * 查看购物车
     *
     * @return
     */
    @Override
    public List<ShoppingCart> getShoppingCart() {
        ShoppingCart shoppingCart = ShoppingCart.builder()
                .userId(BaseContext.getCurrentId())
                .build();
        //只根据用户id查询购物车
        return shoppingCartMapper.selectShoppingCartList(shoppingCart);
    }

    /**
     * 清空购物车
     */
    @Override
    public void cleanShoppingCart() {
        //获取到当前微信用户的id
        Long userId = BaseContext.getCurrentId();
        shoppingCartMapper.cleanShoppingCartByUserId(userId);
    }

    /**
     * 删除一个购物车商品项
     *
     * @param shoppingCartDTO
     */
    @Override
    public void deleteShoppingCartItem(ShoppingCartDTO shoppingCartDTO) {
        //查询指定商品项,这个场景下只查出一条记录
        ShoppingCart shoppingCartItem = new ShoppingCart();
        BeanUtils.copyProperties(shoppingCartDTO, shoppingCartItem);//对象属性拷贝
        shoppingCartItem.setUserId(BaseContext.getCurrentId());
        List<ShoppingCart> shoppingCarts = shoppingCartMapper.selectShoppingCartList(shoppingCartItem);
        if (shoppingCarts != null && !shoppingCarts.isEmpty()) {
            ShoppingCart cart = shoppingCarts.get(0);
            //判断商品数量,决定操作类型
            if (cart.getNumber() > 1) {
                //如果大于1,update操作,使商品数量减1
                cart.setNumber(cart.getNumber() - 1);
                shoppingCartMapper.updateNumber(cart);
            } else {
                //如果小于等于1,delete操作,从表中删除记录
                shoppingCartMapper.deleteShoppingCartItem(cart);
            }
        }

    }
}
