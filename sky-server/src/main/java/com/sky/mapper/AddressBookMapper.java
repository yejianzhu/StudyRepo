package com.sky.mapper;

import com.sky.entity.AddressBook;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface AddressBookMapper {

    /**
     * 查询当前登录用户所有地址信息
     *
     * @param addressBook
     * @return
     */
    List<AddressBook> getAddressBookByUserId(AddressBook addressBook);

    /**
     * 新增地址
     *
     * @param addressBook
     */
    @Insert("insert into address_book(user_id,consignee,sex,phone,province_code,province_name,city_code,city_name,district_code,district_name,detail,label,is_default)" +
            " values (#{userId},#{consignee},#{sex},#{phone},#{provinceCode},#{provinceName},#{cityCode},#{cityName},#{districtCode},#{districtName},#{detail},#{label},#{isDefault})")
    void insertAddressBook(AddressBook addressBook);

    /**
     * 根据地址id查询地址信息(查询回显)
     *
     * @param id
     * @return
     */
    @Select("select * from address_book where id = #{id}")
    AddressBook getAddressBookById(Long id);

    /**
     * 根据地址id修改地址信息
     *
     * @param addressBook
     */
    void updateAddressBook(AddressBook addressBook);

    /**
     * 通过用户id修改地址
     *
     * @param addressBook
     */
    @Update("update address_book set is_default = #{isDefault} where user_id = #{userId}")
    void updateAddressBookByUerId(AddressBook addressBook);


    /**
     * 根据地址id删除地址信息
     *
     * @param id
     */
    @Delete("delete from address_book where id = #{id}")
    void deleteAddressBookById(Long id);
}
