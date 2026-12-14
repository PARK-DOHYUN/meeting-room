package io.github.pdh.meeting_room.room;

import io.github.pdh.meeting_room.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Room extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30,unique = true)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private int floor;

    private  boolean active;

    @Builder
    public Room(
            String name, int capacity,int floor
    ){
        this.name = name;
        this.capacity = capacity;
        this.floor = floor;
        this.active = true;
    }

    public void update(String name,Integer capacity){
        if (name != null) {
            this.name = name;
        }
        if(capacity != null){
            this.capacity = capacity;
        }
    }

    public void toggleActive() {
        this.active = !this.active;
    }
}
