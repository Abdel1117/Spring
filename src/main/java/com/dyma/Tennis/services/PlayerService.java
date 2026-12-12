package com.dyma.Tennis.services;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.dyma.Tennis.data.PlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import com.dyma.Tennis.Player;
import com.dyma.Tennis.PlayerList;
import com.dyma.Tennis.PlayerNotFoundException;
import com.dyma.Tennis.Rank;
import com.dyma.Tennis.PlayerToSave;
import com.dyma.Tennis.RankingCalculator;
import com.dyma.Tennis.data.PlayerRepository;

@Service
public class PlayerService {


    private final Logger log = LoggerFactory.getLogger(PlayerService.class);
    @Autowired
    private PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository){
        this.playerRepository = playerRepository;
    }

    public List<Player> getAllPlayers() {
        log.info("Invoking getAllPlayer()");
        try {
            return playerRepository.findAll().stream()
                    .map(playerEntity -> new Player(
                            playerEntity.getFirstName(),
                            playerEntity.getLastName(),
                            playerEntity.getBirthDate(),
                            new Rank(playerEntity.getRank(), playerEntity.getPoints())))
                    .sorted(Comparator.comparing(player -> player.rank().position()))
                    .collect(Collectors.toList());
        }catch (DataAccessException e){
            log.error("Could not retrive players.");
            throw new PlayerDataRetrievalException(e);
        }
    }

    public Player getByLastName(String lastName) {
        log.info("Invoking getByLastName with lastName={}", lastName);
        try{

            Optional<PlayerEntity> player = playerRepository.findOneByLastNameIgnoreCase(lastName);
            if(player.isEmpty()){
                log.warn("Could not find the player with lastName={}", lastName);
                throw new PlayerNotFoundException((lastName));
            }
            PlayerEntity playerEntity = player.get();
            return new Player(
                    playerEntity.getFirstName(),
                    playerEntity.getLastName(),
                    playerEntity.getBirthDate(),
                    new Rank(playerEntity.getRank(), playerEntity.getPoints()));
        }catch ( DataAccessException e){
            log.error("Could not find player with lastName={}", lastName, e);
            throw new PlayerDataRetrievalException(e);
        }
    }

    public Player create(PlayerToSave playerToSave) {
        log.info("Invoking create with playerToSave={}", playerToSave);
        try{

            Optional<PlayerEntity> player = playerRepository.findOneByLastNameIgnoreCase(playerToSave.lastName());
            if (player.isPresent()) {
                log.warn("Player to create with lastName={} already exists", playerToSave.lastName());

                throw new PlayerAlreadyExistsException(playerToSave.lastName());
            }

            PlayerEntity playerToRegister = new PlayerEntity(
                    playerToSave.lastName(),
                    playerToSave.firstName(),
                    playerToSave.birthDate(),
                    playerToSave.points(),
                    999999999);

            PlayerEntity registeredPlayer = playerRepository.save(playerToRegister);

            RankingCalculator rankingCalculator = new RankingCalculator(playerRepository.findAll());
            List<PlayerEntity> newRanking = rankingCalculator.getNewPlayersRanking();
            playerRepository.saveAll(newRanking);

            return getByLastName(registeredPlayer.getLastName());
        }catch (PlayerDataRetrievalException e){
            log.error("Could not create player {}", playerToSave, e);
            throw new PlayerDataRetrievalException(e);

        }
    }


    public Player update(PlayerToSave playerToSave) {
        log.info("Invoking update with playerToSave={}", playerToSave);
        try{

            Optional<PlayerEntity> playerToUpdate = playerRepository.findOneByLastNameIgnoreCase(playerToSave.lastName());
            if(playerToUpdate.isEmpty()){
                log.warn("Could not update player with lastName={} already exists", playerToSave.lastName());

                throw new PlayerNotFoundException(playerToSave.lastName());
            }
            playerToUpdate.get().setFirstName(playerToSave.firstName());
            playerToUpdate.get().setBirthDate(playerToSave.birthDate());
            playerToUpdate.get().setPoints(playerToSave.points());

            PlayerEntity updatedPlayer = playerRepository.save(playerToUpdate.get());

            RankingCalculator rankingCalculator = new RankingCalculator(playerRepository.findAll());
            List<PlayerEntity> newRanking =  rankingCalculator.getNewPlayersRanking();
            playerRepository.saveAll(newRanking);

            return getByLastName(updatedPlayer.getLastName());
        }catch(PlayerDataRetrievalException e){
            log.error("Could not update player {}", playerToSave, e);
            throw new PlayerDataRetrievalException(e);
        }

    }

    public void delete(String lastName) {
        log.info("Invoking update with lastName={}", lastName);
        try{

            Optional <PlayerEntity> playerToDelete = playerRepository.findOneByLastNameIgnoreCase(lastName);

            if(playerToDelete.isEmpty()){
                log.warn("Could not delete player with lastName={} already exists", lastName);

                throw new PlayerNotFoundException(lastName);
            }

            playerRepository.delete(playerToDelete.get());

            RankingCalculator rankingCalculator = new RankingCalculator(playerRepository.findAll());
            List<PlayerEntity> newRanking = rankingCalculator.getNewPlayersRanking();
            playerRepository.saveAll(newRanking);
        }catch(PlayerDataRetrievalException e){
            log.error("Could not delete player with lastName={}", lastName, e);
            throw new PlayerDataRetrievalException(e);
        }
    }

}
