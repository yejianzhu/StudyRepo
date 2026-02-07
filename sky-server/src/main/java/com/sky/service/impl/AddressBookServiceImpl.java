package com.sky.service.impl;

import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.entity.AddressBook;
import com.sky.mapper.AddressBookMapper;
import com.sky.service.AddressBookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressBookServiceImpl implements AddressBookService {
    @Autowired
    private AddressBookMapper addressBookMapper;


    /**
     * 查询当前登录用户所有地址信息
     *
     * @param addressBook
     * @return
     */
    @Override
    public List<AddressBook> getAddressBookByUserId(AddressBook addressBook) {
        return addressBookMapper.getAddressBookByUserId(addressBook);
    }

    /**
     * 新增地址
     *
     * @param addressBook
     */
    @Override
    public void addAddressBook(AddressBook addressBook) {
        addressBook.setUserId(BaseContext.getCurrentId());//设置为当前登录用户的地址
        addressBook.setIsDefault(StatusConstant.DISABLE);//新增地址,设置为非默认地址
        addressBookMapper.insertAddressBook(addressBook);
    }

    /**
     * 根据地址id查询地址信息(查询回显)
     *
     * @param id
     * @return
     */
    @Override
    public AddressBook getAddressBookById(Long id) {
        return addressBookMapper.getAddressBookById(id);
    }

    /**
     * 根据地址id修改地址信息
     *
     * @param addressBook
     */
    @Override
    public void updateAddressBook(AddressBook addressBook) {
        //修改操作
        addressBookMapper.updateAddressBook(addressBook);
    }

    /**
     * 根据地址id设置默认地址
     *
     * @param addressBook
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultAddressBookById(AddressBook addressBook) {
        //将当前用户的所有地址设置为非默认地址
        addressBook.setUserId(BaseContext.getCurrentId());
        addressBook.setIsDefault(StatusConstant.DISABLE);
        addressBookMapper.updateAddressBookByUerId(addressBook);
        //设置新的默认地址
        addressBook.setIsDefault(StatusConstant.ENABLE);
        addressBookMapper.updateAddressBook(addressBook);
    }

    /**
     * 根据地址id删除地址信息
     *
     * @param id
     */
    @Override
    public void deleteAddressBookById(Long id) {
        addressBookMapper.deleteAddressBookById(id);
    }
}
