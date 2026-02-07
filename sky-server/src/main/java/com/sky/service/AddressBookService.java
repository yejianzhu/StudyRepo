package com.sky.service;

import com.sky.entity.AddressBook;

import java.util.List;

public interface AddressBookService {
    List<AddressBook> getAddressBookByUserId(AddressBook addressBook);

    void addAddressBook(AddressBook addressBook);

    AddressBook getAddressBookById(Long id);

    void updateAddressBook(AddressBook addressBook);

    void setDefaultAddressBookById(AddressBook addressBook);

    void deleteAddressBookById(Long id);
}
