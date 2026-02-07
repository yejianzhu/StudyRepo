package com.sky.controller.user;

import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.entity.AddressBook;
import com.sky.result.Result;
import com.sky.service.AddressBookService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 地址簿
 */
@Slf4j
@RestController
@RequestMapping("/user/addressBook")
public class AddressBookController {
    @Autowired
    private AddressBookService addressBookService;


    /**
     * 查询当前登录用户所有地址信息
     *
     * @return
     */
    @GetMapping("/list")
    public Result<List<AddressBook>> getAddressBookByUserId() {
        log.info("查询当前登录用户所有地址信息");
        AddressBook addressBook = new AddressBook();
        addressBook.setUserId(BaseContext.getCurrentId());//当前登录用户id
        List<AddressBook> addressBookList = addressBookService.getAddressBookByUserId(addressBook);
        return Result.success(addressBookList);
    }

    /**
     * 新增地址
     *
     * @param addressBook
     * @return
     */
    @PostMapping
    public Result<Object> addAddressBook(@RequestBody AddressBook addressBook) {
        log.info("新增地址:{}", addressBook);
        addressBookService.addAddressBook(addressBook);
        return Result.success();
    }

    /**
     * 根据地址id查询地址信息(查询回显)
     *
     * @param id
     * @return
     */
    @GetMapping("/{id}")
    public Result<AddressBook> getAddressBookById(@PathVariable Long id) {
        log.info("根据地址id查询地址信息(查询回显):{}", id);
        AddressBook addressBook = addressBookService.getAddressBookById(id);
        return Result.success(addressBook);
    }


    /**
     * 根据地址id修改地址信息
     *
     * @param addressBook
     * @return
     */
    @PutMapping
    public Result<Object> updateAddressBook(@RequestBody AddressBook addressBook) {
        log.info("根据地址id修改地址信息:{}", addressBook);
        addressBookService.updateAddressBook(addressBook);
        return Result.success();
    }


    /**
     * 根据地址id设置默认地址
     *
     * @param addressBook
     * @return
     */
    @PutMapping("/default")
    public Result<Object> setDefaultAddressBookById(@RequestBody AddressBook addressBook) {
        log.info("根据地址id设置默认地址:{}", addressBook);
        addressBookService.setDefaultAddressBookById(addressBook);
        return Result.success();
    }


    /**
     * 查询默认地址
     *
     * @return
     */
    @GetMapping("/default")
    public Result<AddressBook> getDefaultAddressBook() {
        log.info("查询默认地址");
        AddressBook addressBook = new AddressBook();
        addressBook.setIsDefault(StatusConstant.ENABLE);
        addressBook.setUserId(BaseContext.getCurrentId());
        List<AddressBook> addressBookList = addressBookService.getAddressBookByUserId(addressBook);
        if (addressBookList != null && !addressBookList.isEmpty()) {
            return Result.success(addressBookList.get(0));
        }
        return Result.error("没有查询到默认地址");
    }

    /**
     * 根据地址id删除地址信息
     *
     * @param id
     * @return
     */
    @DeleteMapping
    public Result<Object> deleteAddressBookById(Long id) {
        log.info("根据地址id删除地址信息:{}", id);
        addressBookService.deleteAddressBookById(id);
        return Result.success();
    }
}
