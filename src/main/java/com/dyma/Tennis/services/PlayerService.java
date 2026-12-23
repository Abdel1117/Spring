package com.dyma.Tennis.services;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import com.dyma.Tennis.data.PlayerEntity;
import com.dyma.Tennis.data.PlayerToUpdate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import com.dyma.Tennis.Player;
import com.dyma.Tennis.PlayerList;
import com.dyma.Tennis.PlayerNotFoundException;
import com.dyma.Tennis.Rank;
import com.dyma.Tennis.PlayerToCreate;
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
                            playerEntity.getIdentifier(),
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

    public Player getByIdentifier(UUID identifier) {
        log.info("Invoking getByIdentifier with lastName={}", identifier);
        try{

            Optional<PlayerEntity> player = playerRepository.findOneByIdentifier(identifier);
            if(player.isEmpty()){
                log.warn("Could not find the player with identifier={}", identifier);
                throw new PlayerNotFoundException((identifier));
            }
            PlayerEntity playerEntity = player.get();
            return new Player(
                    playerEntity.getIdentifier(),
                    playerEntity.getFirstName(),
                    playerEntity.getLastName(),
                    playerEntity.getBirthDate(),
                    new Rank(playerEntity.getRank(), playerEntity.getPoints()));
        }catch ( DataAccessException e){
            log.error("Could not find player with identifier={}", identifier, e);
            throw new PlayerDataRetrievalException(e);
        }
    }

    public Player create(PlayerToCreate playerToCreate) {
        log.info("Invoking create with playerToCreate={}", playerToCreate);

        try {
            Optional<PlayerEntity> player = playerRepository.findOneByFirstNameIgnoreCaseAndLastNameIgnoreCaseAndBirthDate(
                    playerToCreate.firstName(), playerToCreate.lastName(), playerToCreate.birthDate());
            if (player.isPresent()) {
                log.warn("Player to create with firstName={} lastName={} and birthDate={} already exists",
                        playerToCreate.firstName(), playerToCreate.lastName(), playerToCreate.birthDate());
                throw new PlayerAlreadyExistsException(playerToCreate.firstName(), playerToCreate.lastName(), playerToCreate.birthDate());
            }

            PlayerEntity playerToRegister = new PlayerEntity(
                    UUID.randomUUID(),
                    playerToCreate.lastName(),
                    playerToCreate.firstName(),
                    playerToCreate.birthDate(),
                    playerToCreate.points(),
                    999999999);

            PlayerEntity registeredPlayer = playerRepository.save(playerToRegister);

            RankingCalculator rankingCalculator = new RankingCalculator(playerRepository.findAll());
            List<PlayerEntity> newRanking = rankingCalculator.getNewPlayersRanking();
            playerRepository.saveAll(newRanking);

            return this.getByIdentifier(registeredPlayer.getIdentifier());
        } catch (DataAccessException e) {
            log.error("Could not create player={}", playerToCreate, e);
            throw new PlayerDataRetrievalException(e);
        }
    }


    public Player update(PlayerToUpdate playerToUpdate) {
        log.info("Invoking update with PlayerToUpdate={}", playerToUpdate);
        try{

            Optional<PlayerEntity> existingPlayer = playerRepository.findOneByIdentifier(playerToUpdate.identifier());

            if(existingPlayer.isEmpty()){
                log.warn("Could not update player with identifier={} already exists", playerToUpdate.identifier());

                throw new PlayerNotFoundException(playerToUpdate.identifier());
            }


            Optional<PlayerEntity> potentiallyDuplicatePlayer =  playerRepository.findOneByFirstNameIgnoreCaseAndLastNameIgnoreCaseAndBirthDate(playerToUpdate.firstName(), playerToUpdate.lastName(), playerToUpdate.birthDate());


            if(potentiallyDuplicatePlayer.isPresent()){
                log.warn("Player to update with firstName={} lastName={} birstDate={} already exist.",
                        playerToUpdate.firstName(), playerToUpdate.lastName(), playerToUpdate.birthDate());
                throw new PlayerAlreadyExistsException(playerToUpdate.firstName(), playerToUpdate.lastName(), playerToUpdate.birthDate());
            }


            existingPlayer.get().setFirstName(playerToUpdate.firstName());
            existingPlayer.get().setLasName(playerToUpdate.lastName());

            existingPlayer.get().setBirthDate(playerToUpdate.birthDate());
            existingPlayer.get().setPoints(playerToUpdate.points());

            PlayerEntity updatedPlayer = playerRepository.save(existingPlayer.get());

            RankingCalculator rankingCalculator = new RankingCalculator(playerRepository.findAll());
            List<PlayerEntity> newRanking =  rankingCalculator.getNewPlayersRanking();
            playerRepository.saveAll(newRanking);

            return getByIdentifier(updatedPlayer.getIdentifier());
        }catch(PlayerDataRetrievalException e){
            log.error("Could not update player {}", playerToUpdate, e);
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
