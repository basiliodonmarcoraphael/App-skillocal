package com.example.skillocal_final;

public class User {

    private Integer user_id;

    private String role;
    private String email;
    private String firstName;
    private String middleName;
    private  String lastName;
    private  String suffix;
    private  String status;
    private  String birthDate;

    private  String sex;
    private  String civilStatus;
    private  String address;
    private  String contact_number;

    private String street;

    private String barangay;
    private String city;
    private String municipality;

    private  String password;

    public User(){} // for retrofit



    public User(
            String email,
            String firstName,
            String middleName, String lastName, String suffix,
            String birthDate, String sex, String civilStatus, String contact_number, String street, String barangay, String city, String municipality)
    {

//        this.user_id = user_id;
        this.email = email;

        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.suffix = suffix;
        this.status = status;
        this.birthDate = birthDate;
        this.sex = sex;
        this.civilStatus = civilStatus;
        this.address = address;
        this.contact_number = contact_number;
        this.street = street;
        this.barangay = barangay;
        this.city = city;
        this.municipality = municipality;

    }

    public Integer getUserId(){return user_id;}
    public String getEmail(){return email;}

    public String getFName(){ return firstName;}
    public String getMName(){return middleName;}
    public String getLName(){return  lastName;}
    public String getSuffix(){return suffix;}

    public String getStatus(){return status;}
    public String getBirthDate(){return birthDate;}

    public String getSex(){return sex;}
    public String getCivilStatus(){return civilStatus;}

    public String getAddress(){return address;}
    public String getContactNumber(){return contact_number;}
    public String getStreet(){return street;}
    public String getCity(){return city;}
    public String getBarangay(){return barangay;}
    public String getMunicipality(){return municipality;}
    public String getRole(){return role;}



    public void setUser_id(int id){
        this.user_id = id;
    }

    public void setFirstName(String name){
        this.firstName = name;
    }



}
