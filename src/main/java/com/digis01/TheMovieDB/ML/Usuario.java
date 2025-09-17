
package com.digis01.TheMovieDB.ML;

public class Usuario {
    
    private String Username;
    private String Password;
    
    public Usuario() {}
    
    public Usuario(String username, String  password) {
        this.Username = username;
        this.Password = password;
    }
    
    //Getter y Setter de UserName
    public String getUsername() {
        return Username;
    }

    public void setUsername(String UserName) {
        this.Username = UserName;
    }
    
    //Getter y Setter de Password
    public String getPassword() {
        return Password;
    }

    public void setPassword(String Password) {
        this.Password = Password;
    }
    
    
 
}
