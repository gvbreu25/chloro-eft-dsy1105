package cl.duoc.chloro;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.time.format.*;
import java.util.List;

@RestController @RequestMapping("/api")
public class MeasurementController {
    private final MeasurementRepository repo;
    private final RangeRepository ranges;
    private final FollowUps actions;
    private final Access access;
    private final DemoPointController points;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
        .withResolverStyle(ResolverStyle.STRICT);
    private static final ZoneId CHILE = ZoneId.of("America/Santiago");

    MeasurementController(MeasurementRepository repo,RangeRepository ranges,FollowUps actions,
                          Access access,DemoPointController points) {
        this.repo=repo;
        this.ranges=ranges;
        this.actions=actions;
        this.access=access;
        this.points=points;
    }
    @GetMapping("/ranges")
    Limits limits() { return ranges.findById(1).orElseGet(Limits::new); }

    @PutMapping("/ranges")
    Limits change(@RequestHeader("Authorization") String token,@RequestBody Limits value) {
        access.require(token,"SUPERVISOR");
        value.validate();
        value.id=1;
        return ranges.save(value);
    }
    @GetMapping("/measurements")
    public List<Measurement> all(@RequestHeader("Authorization") String token,
                                 @RequestParam(required=false) String farm) {
        access.read(token);
        return farm==null || farm.isBlank() ? repo.findAllByOrderByMeasuredAtDesc()
            : repo.findByFarmIgnoreCaseOrderByMeasuredAtDesc(farm);
    }
    @GetMapping("/measurements/{id}")
    public Measurement byId(@RequestHeader("Authorization") String token,@PathVariable Long id) {
        access.read(token);
        return get(id);
    }
    private Measurement get(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private Measurement save(Measurement value) {
        try {
            var time=LocalDateTime.parse(value.measuredAt,DATE);
            if(time.isAfter(LocalDateTime.now(CHILE).plusMinutes(1))) throw bad();
        } catch(DateTimeException e) { throw bad(); }
        if(!points.all().contains(new DemoPointController.MonitoringPoint(value.farm,value.shed,value.point))) throw bad();
        limits().classify(value);
        return repo.save(value);
    }
    private ResponseStatusException bad() { return new ResponseStatusException(HttpStatus.BAD_REQUEST); }

    @PostMapping("/measurements") @ResponseStatus(HttpStatus.CREATED)
    synchronized Measurement create(@RequestHeader("Authorization") String token,@Valid @RequestBody Measurement value) {
        access.require(token,"OPERARIO","SUPERVISOR");
        value.id=null;
        return repo.findByRequestId(value.requestId).orElseGet(() -> save(value));
    }
    @PutMapping("/measurements/{id}")
    Measurement update(@RequestHeader("Authorization") String token,@PathVariable Long id,
                       @Valid @RequestBody Measurement value) {
        access.require(token,"SUPERVISOR");
        var existing=get(id);
        value.id=id;
        value.requestId=existing.requestId;
        value.source=existing.source;
        return save(value);
    }
    @DeleteMapping("/measurements/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    public void delete(@RequestHeader("Authorization") String token,@PathVariable Long id) {
        access.require(token);
        get(id);
        actions.deleteByMeasurementId(id);
        repo.deleteById(id);
    }
    @GetMapping("/actions")
    List<FollowUp> history(@RequestHeader("Authorization") String token) {
        access.read(token);
        return actions.findAll();
    }
    @PostMapping("/actions")
    synchronized FollowUp add(@RequestHeader("Authorization") String token,@Valid @RequestBody FollowUp a) {
        access.require(token,"OPERARIO","SUPERVISOR");
        if(a.resolved) access.require(token,"SUPERVISOR");
        var previous=actions.findByRequestId(a.requestId);
        if(previous.isPresent()) return previous.get();
        if(a.description.trim().length()<5 || get(a.measurementId).status.equals("NORMAL") ||
            actions.existsByMeasurementIdAndResolvedTrue(a.measurementId)) throw bad();
        a.id=null;
        a.createdAt=LocalDateTime.now(CHILE).format(DATE);
        return actions.save(a);
    }
}
