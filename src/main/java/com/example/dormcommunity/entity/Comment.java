package com.example.dormcommunity.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private  Long id; //id

    @Column(nullable = false)
    private String content; //글 내용

    @Column(nullable = false)
    private String author; //작성자

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name ="team_post_id" )
    private TeamPost teamPost;

    public  Comment(String content, String author, TeamPost teamPost){
        this.content=content;
        this.author = author;
        this.teamPost = teamPost;
    }

    public Comment(Object content, Object author) {
    }
}
